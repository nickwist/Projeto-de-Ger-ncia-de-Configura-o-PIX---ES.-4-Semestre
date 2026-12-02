package service;
//regras de ngc,
//validacao de saldo;
//transferencia
//registro de historico
//pendencias
//BD e sql
import database.Conexao;
import java.sql.*;
//importar as informaçoes das contas e da transação
import model.ContaBancaria;
import model.StatusTransacao;
import model.Transacao;
//listas
import java.util.ArrayList;
import java.util.List;
//informar a hora e data
import java.time.LocalDate;
import java.time.LocalDateTime;
//valores decimais
import java.math.BigDecimal;

public class TransacaoService {
	//gerencia: transaçoes e consultas
	// regras antifraude: violar qualquer uma recusa a transferência e bloqueia a conta de origem
	private static final BigDecimal LIMITE_TRANSFERENCIA = new BigDecimal("10000.00"); // por transferência
	private static final BigDecimal LIMITE_SOMA_60_MIN = new BigDecimal("10000.00");   // soma em 60 minutos
	private static final int MAX_TRANSFERENCIAS_2_MIN = 5;                           // quantidade em 2 minutos
	private final ContaService contas = new ContaService();

	//consultar o saldo da conta, retornando quanto tem ainda
	public double consultarSaldo(ContaBancaria conta) {
		if(conta == null) {
			throw new IllegalArgumentException("Fail: Conta Inválida");
		}

		String sql = "SELECT saldo FROM contas WHERE numero_conta = ?";

		try (Connection conn = Conexao.getConnection();
				PreparedStatement stmt = conn.prepareStatement(sql)) {

				stmt.setString(1, conta.getNumeroConta());

				try (ResultSet rs = stmt.executeQuery()) {
					if (rs.next()) {
						return rs.getBigDecimal("saldo").doubleValue();
					}
					throw new IllegalArgumentException("Conta não encontrada");
				}
			} catch (SQLException e) {
				throw new RuntimeException("Erro ao consultar saldo da conta.", e);
			}
		}
	//executar transaçao Pix
	//adicionar transacao ao histórico(lista)
	//validar o saldo e a transferencia entre conta origem e de destino, atualizando os valores

	public Transacao execuTransacao(ContaBancaria origem, ContaBancaria destino, double valor) {

    if (origem == null || destino == null) {
        throw new IllegalArgumentException("As contas são obrigatórias.");
    }

    if (origem.getNumeroConta().equals(destino.getNumeroConta())) {
        throw new IllegalArgumentException("A conta de origem não pode ser igual à conta de destino.");
    }

    // o limite de valor é checado dentro da transação, porque violá-lo bloqueia a conta
    if (valor <= 0) {
        throw new IllegalArgumentException("Valor inválido.");
    }

    String sqlSaldo = """
        SELECT saldo, bloqueada FROM contas
        WHERE numero_conta = ? FOR UPDATE
        """;

    try (Connection conn = Conexao.getConnection()) {
        conn.setAutoCommit(false);

        try {
            BigDecimal saldoOrigem;
            BigDecimal saldoDestino;

            // Consultar e bloquear a conta de origem.
            try (PreparedStatement stmt = conn.prepareStatement(sqlSaldo)) {
                stmt.setString(1, origem.getNumeroConta());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Conta de origem não encontrada.");
                    }

                    if (rs.getBoolean("bloqueada")) {
                        throw new IllegalStateException("Conta de origem bloqueada.");
                    }

                    saldoOrigem = rs.getBigDecimal("saldo");
                }
            }

            // Consultar e bloquear a conta de destino.
            try (PreparedStatement stmt = conn.prepareStatement(sqlSaldo)) {
                stmt.setString(1, destino.getNumeroConta());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Conta de destino não encontrada.");
                    }

                    if (rs.getBoolean("bloqueada")) {
                        throw new IllegalStateException("Conta de destino bloqueada.");
                    }

                    saldoDestino = rs.getBigDecimal("saldo");
                }
            }

            BigDecimal valorDecimal = BigDecimal.valueOf(valor);

            if (saldoOrigem.compareTo(valorDecimal) < 0) {
                throw new IllegalArgumentException("Saldo insuficiente.");
            }

            // Regras antifraude. A conta de origem já está travada (FOR UPDATE),
            // então transferências simultâneas da mesma conta não furam a contagem.
            String motivoBloqueio = verificarRegrasAntifraude(conn, origem.getNumeroConta(), valorDecimal);
            if (motivoBloqueio != null) {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE contas SET bloqueada = TRUE WHERE numero_conta = ?")) {
                    stmt.setString(1, origem.getNumeroConta());
                    stmt.executeUpdate();
                }
                // commit antes de recusar: senão o rollback do catch desfaria o bloqueio
                conn.commit();
                origem.bloquearConta();
                throw new BloqueioSegurancaException(motivoBloqueio);
            }

            BigDecimal novoSaldoOrigem = saldoOrigem.subtract(valorDecimal);
            BigDecimal novoSaldoDestino = saldoDestino.add(valorDecimal);

            String sqlAtualizar = """
                UPDATE contas SET saldo = ? WHERE numero_conta = ?
                """;

            try (PreparedStatement stmt = conn.prepareStatement(sqlAtualizar)) {
                stmt.setBigDecimal(1, novoSaldoOrigem);
                stmt.setString(2, origem.getNumeroConta());
                stmt.executeUpdate();

                stmt.setBigDecimal(1, novoSaldoDestino);
                stmt.setString(2, destino.getNumeroConta());
                stmt.executeUpdate();
            }

            String sqlInserir = """
                INSERT INTO transacoes
                    (conta_origem, conta_destino, valor, tipo, status, data_hora)
                VALUES (?, ?, ?, 'PIX', 'CONCLUIDA', CURRENT_TIMESTAMP)
                RETURNING id, data_hora
                """;

            int id;
            LocalDateTime dataHora;

            try (PreparedStatement stmt = conn.prepareStatement(sqlInserir)) {
                stmt.setString(1, origem.getNumeroConta());
                stmt.setString(2, destino.getNumeroConta());
                stmt.setBigDecimal(3, valorDecimal);

                try (ResultSet rs = stmt.executeQuery()) {
                    rs.next();
                    id = rs.getInt("id");
                    dataHora = rs.getTimestamp("data_hora").toLocalDateTime();
                }
            }

            conn.commit();

            origem.setSaldo(novoSaldoOrigem.doubleValue());
            destino.setSaldo(novoSaldoDestino.doubleValue());

            return new Transacao(
                id, origem, destino, valor,
                StatusTransacao.CONCLUIDA, dataHora
            );

        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao executar transferência PIX.", e);
    }
	}

	// Retorna o motivo do bloqueio, ou null se a transferência pode seguir.
	// A transferência atual entra na soma e na contagem. Contam as transferências
	// PIX enviadas pela conta com status CONCLUIDA ou ESTORNADA.
	private String verificarRegrasAntifraude(Connection conn, String numeroConta, BigDecimal valor)
			throws SQLException {

		if (valor.compareTo(LIMITE_TRANSFERENCIA) > 0) {
			return "Transferência acima de R$ 10.000,00. Conta bloqueada por segurança.";
		}

		String sql = """
			SELECT
				COALESCE(SUM(valor), 0) AS soma_60_min,
				COUNT(*) FILTER (WHERE data_hora > LOCALTIMESTAMP - INTERVAL '2 minutes') AS qtd_2_min
			FROM transacoes
			WHERE conta_origem = ?
			  AND tipo = 'PIX'
			  AND status IN ('CONCLUIDA', 'ESTORNADA')
			  AND data_hora >= LOCALTIMESTAMP - INTERVAL '60 minutes'
			""";

		try (PreparedStatement stmt = conn.prepareStatement(sql)) {
			stmt.setString(1, numeroConta);

			try (ResultSet rs = stmt.executeQuery()) {
				rs.next();
				BigDecimal soma = rs.getBigDecimal("soma_60_min").add(valor);
				int quantidade = rs.getInt("qtd_2_min") + 1;

				if (soma.compareTo(LIMITE_SOMA_60_MIN) > 0) {
					return "Soma das transferências nos últimos 60 minutos acima de R$ 10.000,00. Conta bloqueada por segurança.";
				}
				if (quantidade > MAX_TRANSFERENCIAS_2_MIN) {
					return "Mais de " + MAX_TRANSFERENCIAS_2_MIN
					       + " transferências em menos de 2 minutos. Conta bloqueada por segurança.";
				}
			}
		}

		return null;
	}

	// CANCELAR apenas UMA TRANSAÇAO PENDENTE
	public boolean cancelarTransacao(int id) {
		String sql = """
			UPDATE transacoes
			SET status = 'CANCELADA'
			WHERE id = ? AND status = 'PENDENTE'
			""";

		try (Connection conn = Conexao.getConnection();
			PreparedStatement stmt = conn.prepareStatement(sql)) {

			stmt.setInt(1, id);
			return stmt.executeUpdate() > 0;

		} catch (SQLException e) {
			throw new RuntimeException("Erro ao cancelar transação.", e);
		}
	}

	//estornar uma transação concluída
	public boolean estornarTransacao(int id) {
		try (Connection conn = Conexao.getConnection()) {
			conn.setAutoCommit(false);

			try {
				String origem;
				String destino;
				BigDecimal valor;

				String sqlBuscar = """
					SELECT conta_origem, conta_destino, valor, status
					FROM transacoes
					WHERE id = ?
					FOR UPDATE
					""";

				try (PreparedStatement stmt = conn.prepareStatement(sqlBuscar)) {
					stmt.setInt(1, id);

					try (ResultSet rs = stmt.executeQuery()) {
						if (!rs.next() ||
							!StatusTransacao.CONCLUIDA.name().equals(rs.getString("status"))) {
							conn.rollback();
							return false;
						}

						origem = rs.getString("conta_origem");
						destino = rs.getString("conta_destino");
						valor = rs.getBigDecimal("valor");
					}
				}

				String sqlSaldo = """
					SELECT saldo FROM contas
					WHERE numero_conta = ? FOR UPDATE
					""";

				BigDecimal saldoOrigem;
				BigDecimal saldoDestino;

				try (PreparedStatement stmt = conn.prepareStatement(sqlSaldo)) {
					stmt.setString(1, origem);

					try (ResultSet rs = stmt.executeQuery()) {
						if (!rs.next()) {
							conn.rollback();
							return false;
						}
						saldoOrigem = rs.getBigDecimal("saldo");
					}

					stmt.setString(1, destino);

					try (ResultSet rs = stmt.executeQuery()) {
						if (!rs.next()) {
							conn.rollback();
							return false;
						}
						saldoDestino = rs.getBigDecimal("saldo");
					}
				}

				if (saldoDestino.compareTo(valor) < 0) {
					conn.rollback();
					return false;
				}

				String sqlAtualizar = """
					UPDATE contas SET saldo = ? WHERE numero_conta = ?
					""";

				try (PreparedStatement stmt = conn.prepareStatement(sqlAtualizar)) {
					stmt.setBigDecimal(1, saldoOrigem.add(valor));
					stmt.setString(2, origem);
					stmt.executeUpdate();

					stmt.setBigDecimal(1, saldoDestino.subtract(valor));
					stmt.setString(2, destino);
					stmt.executeUpdate();
				}

				try (PreparedStatement stmt = conn.prepareStatement(
						"UPDATE transacoes SET status = 'ESTORNADA' WHERE id = ?")) {
					stmt.setInt(1, id);
					stmt.executeUpdate();
				}

				conn.commit();
				return true;

			} catch (Exception e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new RuntimeException("Erro ao estornar transação.", e);
		}
	}

	//retornando o histórico completo de transações
	public List<Transacao> getHistoricoTransacoes() {
		return ListarTodas();
	}
	///////CONSULTAS E NOTIFICACOES, BRANCH feature/consultas-e-notificacoes

	//listando todas as transações
	public List<Transacao> ListarTodas() {
		return consultar("SELECT * FROM transacoes ORDER BY data_hora DESC, id DESC", stmt -> {}); 
	}

	public List<Transacao> listarPorConta(String numeroConta) {
    String sql = "SELECT * FROM transacoes WHERE conta_origem = ? OR conta_destino = ? ORDER BY data_hora DESC";

    return consultar(sql, stmt -> {
        stmt.setString(1, numeroConta);
        stmt.setString(2, numeroConta);
    });
	}

	public Transacao buscarPorId(int id) {
		List<Transacao> resultado = consultar(
			"SELECT * FROM transacoes WHERE id = ?",
			stmt -> stmt.setInt(1, id)
		);

		if (resultado.isEmpty()) {
			throw new IllegalArgumentException("Transação não encontrada.");
		}

		return resultado.get(0);
	}

	//filtrando por data(certificando que ela existe)
	public List<Transacao> filtrarPorData(LocalDate dataDesejada) {
		if(dataDesejada == null) {
			throw new IllegalArgumentException("Insira uma data válida.");
		}

		return consultar("SELECT * FROM transacoes WHERE DATE(data_hora) = ? ORDER BY data_hora DESC",
        stmt -> stmt.setDate(1, Date.valueOf(dataDesejada)));
	}

	//envio de notificacoes
	//importar transacao e usuario

	//enviar tipo um popup só pra dar o feedback da transacao
	//caso a transacao n foi bem sucedida(ou seja, transacao nula, e o usuario de destino tbm n recebeu nada)
	//melhor criar uma classe pra isso, pra gerência de feedback?


	////GERANDO RELATORIOS
	//reunir todas as transaçoes que envolvem o usuario
	public List<Transacao> gerarRelatorioPorUsuario(int idUsuario) {
		String sql = """
		SELECT t.*
		FROM transacoes t 
		JOIN contas o ON o.numero_conta = t.conta_origem
		JOIN contas d ON d.numero_conta = t.conta_destino 
		WHERE o.usuario_id = ? OR d.usuario_id = ? 
		ORDER BY t.data_hora DESC
		""";

			return consultar(sql, stmt -> {
				stmt.setInt(1, idUsuario);
				stmt.setInt(2, idUsuario);
			});
		}

	//gerar por período

	//filtrar as transaçoes que ocorreram no periodo x
	//colocar elas em uma lista e retorná-las
	public List<Transacao> gerarRelatorioPorPeriodo(LocalDate inicio, LocalDate fim ) {
		if (inicio == null || fim == null) {
        	throw new IllegalArgumentException("Informe as datas de início e fim.");
    	}

		if (inicio.isAfter(fim)) {
			throw new IllegalArgumentException("Data de início não pode ser maior que a final.");
		}

		String sql = """
			SELECT * FROM transacoes
			WHERE data_hora >= ? AND data_hora < ?
			ORDER BY data_hora DESC
			""";

		return consultar(sql, stmt -> {
			stmt.setTimestamp(1, Timestamp.valueOf(inicio.atStartOfDay()));
			stmt.setTimestamp(2, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
		});
	}
	private List<Transacao> consultar(String sql, Parametros parametros) {
		List<Transacao> lista = new ArrayList<>();

		try (Connection conn = Conexao.getConnection();
			PreparedStatement stmt = conn.prepareStatement(sql)) {

			parametros.configurar(stmt);

			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					ContaBancaria origem = contas.buscarPorNumero(
						rs.getString("conta_origem")
					).orElseThrow(() -> new RuntimeException("Conta de origem não encontrada."));

					ContaBancaria destino = contas.buscarPorNumero(
						rs.getString("conta_destino")
					).orElseThrow(() -> new RuntimeException("Conta de destino não encontrada."));

					Transacao t = new Transacao(
						rs.getInt("id"),
						origem,
						destino,
						rs.getBigDecimal("valor").doubleValue(),
						StatusTransacao.valueOf(rs.getString("status")),
						rs.getTimestamp("data_hora").toLocalDateTime()
					);

					lista.add(t);
				}
			}

			return lista;

		} catch (SQLException e) {
			throw new RuntimeException("Erro ao consultar transações.", e);
		}
	}
	
	@FunctionalInterface
	private interface Parametros {
		void configurar(PreparedStatement stmt) throws SQLException;
	}
}