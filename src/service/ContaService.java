package service; //Aqui mantemos tudo relacionado a conta (criar, buscar, atualizar, receber, transferir)

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import database.Conexao;
import service.PixService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import model.ContaBancaria;
import model.Usuario;
import model.ChavePix;

public class ContaService {
	private PixService pixService = new PixService();
	//private List<String> chavesPix = new ArrayList<>(); //aqui só guardamos textos soltos aqui

	public ContaBancaria criarConta(String numeroConta, Usuario dono) {
		String sql = "INSERT INTO contas (numero_conta, usuario_id) VALUES (?, ?)";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numeroConta);
        	stmt.setInt(2, dono.getId());

        	stmt.executeUpdate();

        	return new ContaBancaria(numeroConta, dono);

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao criar conta.", e);
		}
	}

	public Optional<ContaBancaria> buscarPorNumero(String numero) {
    	String sql = """
        	SELECT c.numero_conta, c.saldo, c.bloqueada,
            	   u.id, u.nome, u.cpf, u.email, u.telefone, u.senha_hash
        	FROM contas c
        	JOIN usuarios u ON c.usuario_id = u.id
        	WHERE c.numero_conta = ?
        	""";

    	try (Connection conexao = Conexao.getConnection();
         	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numero);

        	try (ResultSet rs = stmt.executeQuery()) {
            	if (rs.next()) {
                	Usuario dono = new Usuario(
                    	rs.getInt("id"),
                    	rs.getString("nome"),
                    	rs.getString("cpf"),
                    	rs.getString("email"),
                    	rs.getString("telefone"),
                    	rs.getString("senha_hash"),
                    	true
                	);

                	ContaBancaria conta = new ContaBancaria(
                    	rs.getString("numero_conta"), dono
                	);

                	conta.setSaldo(rs.getDouble("saldo"));

                	if (rs.getBoolean("bloqueada")) {
                    	conta.bloquearConta();
                	}

					conta.getChavesPix().addAll(listarChavesPix(conta.getNumeroConta())); // Adiciona as chaves PIX associadas à conta

                	return Optional.of(conta);
            	}
        	}

        	return Optional.empty();

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao buscar conta.", e);
    	}
	}

	public Optional<ContaBancaria> buscarPorChavePix(String valorChave) {
		String sql = """
        SELECT c.numero_conta, c.saldo, c.bloqueada,
               u.id, u.nome, u.cpf, u.email, u.telefone, u.senha_hash
        FROM contas c
        JOIN usuarios u ON c.usuario_id = u.id
        JOIN chaves_pix cp ON cp.conta_numero = c.numero_conta
        WHERE cp.chave = ?
        """;

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, valorChave);

        	try (ResultSet rs = stmt.executeQuery()) {
            	if (rs.next()) {
                	Usuario dono = new Usuario(
                    	rs.getInt("id"),
                    	rs.getString("nome"),
                    	rs.getString("cpf"),
                    	rs.getString("email"),
                    	rs.getString("telefone"),
                    	rs.getString("senha_hash"),
                   		true
                	);

                	ContaBancaria conta = new ContaBancaria(
                    	rs.getString("numero_conta"), dono
                	);

                	conta.setSaldo(rs.getDouble("saldo"));

                	if (rs.getBoolean("bloqueada")) {
                   		conta.bloquearConta();
                	}

					conta.getChavesPix().addAll(listarChavesPix(conta.getNumeroConta()));

                	return Optional.of(conta);
            	}
        	}

        	return Optional.empty();

    	} 	catch (SQLException e) {
        	throw new RuntimeException("Erro ao buscar conta pela chave PIX.", e);
    	}
	}
	public boolean atualizarConta(String numeroAntigo, String novoNumero, Usuario novoDono) {
		String sql = """
        UPDATE contas
        SET numero_conta = COALESCE(NULLIF(?, ''), numero_conta),
            usuario_id = COALESCE(?, usuario_id)
        WHERE numero_conta = ?
        """;

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, novoNumero);

        	if (novoDono != null) {
            	stmt.setInt(2, novoDono.getId());
        	} else {
            	stmt.setNull(2, java.sql.Types.INTEGER);
        	}

        	stmt.setString(3, numeroAntigo);

        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao atualizar conta.", e);
    	}
	}

	public boolean removerConta(String numero) {
		String sql = "DELETE FROM contas WHERE numero_conta = ?";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numero);

        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao remover conta.", e);
    	}
	}

	public List<ContaBancaria> listarContas() {
		List<ContaBancaria> lista = new ArrayList<>();

    String sql = """
        SELECT c.numero_conta, c.saldo, c.bloqueada,
               u.id, u.nome, u.cpf, u.email, u.telefone, u.senha_hash
        FROM contas c
        JOIN usuarios u ON c.usuario_id = u.id
        """;

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql);
        	ResultSet rs = stmt.executeQuery()) {

        	while (rs.next()) {
            	Usuario dono = new Usuario(
                	rs.getInt("id"),
                	rs.getString("nome"),
                	rs.getString("cpf"),
                	rs.getString("email"),
                	rs.getString("telefone"),
                	rs.getString("senha_hash"),
                	true
            	);

            	ContaBancaria conta = new ContaBancaria(
                	rs.getString("numero_conta"), dono
            	);

            	conta.setSaldo(rs.getDouble("saldo"));

            	if (rs.getBoolean("bloqueada")) {
                	conta.bloquearConta();
            	}

				conta.getChavesPix().addAll(listarChavesPix(conta.getNumeroConta()));

            	lista.add(conta);
        	}

        	return lista;

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao listar contas.", e);
    		}
	}

	public boolean associarChavePix(String numeroConta, String chave, String tipo) { //é pra associar uma conta específica, com validação
		if (!tipo.equalsIgnoreCase("ALEATORIA") &&!pixService.validarChave(chave, tipo)) {
        	return false;
    	}

    	if (buscarPorChavePix(chave).isPresent()) {
        	return false;
    	}

    	if (buscarPorNumero(numeroConta).isEmpty()) {
        	return false;
    	}

    	String sql = """
        	INSERT INTO chaves_pix (conta_numero, chave, tipo)
        	VALUES (?, ?, ?)
        	""";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numeroConta);
        	stmt.setString(2, chave);
        	stmt.setString(3, tipo.toUpperCase());

        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
       		throw new RuntimeException("Erro ao associar chave PIX.", e);
    	}
	}

	public boolean alterarChavePix(String chaveAntiga, String novaChave) {

    String sqlBusca = "SELECT tipo FROM chaves_pix WHERE chave = ?";

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement busca = conexao.prepareStatement(sqlBusca)) {

        busca.setString(1, chaveAntiga);

        String tipo;

        try (ResultSet rs = busca.executeQuery()) {
            if (!rs.next()) {
                return false;
            }

            tipo = rs.getString("tipo");
        }

        if (!pixService.validarChave(novaChave, tipo)) {
            return false;
        }

        String sql = "UPDATE chaves_pix SET chave = ? WHERE chave = ?";

        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setString(1, novaChave);
            stmt.setString(2, chaveAntiga);

            return stmt.executeUpdate() > 0;
        }

    } 	catch (SQLException e) {
        	if ("23505".equals(e.getSQLState())) {
            	return false;
        	}

        	throw new RuntimeException("Erro ao alterar chave PIX.", e);
    	}
	}

	public boolean chavePixEstaAtiva(String valorChave) {
    	String sql = "SELECT suspensa FROM chaves_pix WHERE chave = ?";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, valorChave);

        	try (ResultSet rs = stmt.executeQuery()) {
            	return rs.next() && !rs.getBoolean("suspensa");
        	}

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao verificar status da chave PIX.", e);
    	}
	}
	
	public boolean removerChavePix(String chave) {
    	String sql = "DELETE FROM chaves_pix WHERE chave = ?";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, chave);
        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
       		throw new RuntimeException("Erro ao remover chave PIX.", e);
    	}
	}

	public boolean receberViaPix(String chave, double valor) {
		if (valor <= 0) {
        return false;
    }

    String sql = """
        UPDATE contas
        SET saldo = saldo + ?
        WHERE numero_conta = (
            SELECT conta_numero
            FROM chaves_pix
            WHERE chave = ? AND suspensa = FALSE
        )
        AND bloqueada = FALSE
        """;

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setDouble(1, valor);
        stmt.setString(2, chave);

        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao receber PIX.", e);
    }
	}

	public boolean transferirViaPix(String chaveOrigem, String chaveDestino, double valor) {
		if (valor <= 0 || chaveOrigem.equals(chaveDestino)) {
        return false;
    }

    String sqlDebito = """
        UPDATE contas
        SET saldo = saldo - ?
        WHERE numero_conta = (
            SELECT conta_numero
            FROM chaves_pix
            WHERE chave = ? AND suspensa = FALSE
        )
        AND bloqueada = FALSE
        AND saldo >= ?
        """;

    String sqlCredito = """
        UPDATE contas
        SET saldo = saldo + ?
        WHERE numero_conta = (
            SELECT conta_numero
            FROM chaves_pix
            WHERE chave = ? AND suspensa = FALSE
        )
        AND bloqueada = FALSE
        """;

    try (Connection conexao = Conexao.getConnection()) {
        conexao.setAutoCommit(false);

        try {
            int debito;

            try (PreparedStatement stmt = conexao.prepareStatement(sqlDebito)) {
                stmt.setDouble(1, valor);
                stmt.setString(2, chaveOrigem);
                stmt.setDouble(3, valor);

                debito = stmt.executeUpdate();
            }

            if (debito == 0) {
                conexao.rollback();
                return false;
            }

            int credito;

            try (PreparedStatement stmt = conexao.prepareStatement(sqlCredito)) {
                stmt.setDouble(1, valor);
                stmt.setString(2, chaveDestino);

                credito = stmt.executeUpdate();
            }

            if (credito == 0) {
                conexao.rollback();
                return false;
            }

            conexao.commit();
            return true;

        } catch (SQLException e) {
            conexao.rollback();
            throw e;
        }

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao transferir PIX.", e);
    }
	}

	public boolean suspenderChavePix(String valorChave) {
	String sql = """
        UPDATE chaves_pix
        SET suspensa = TRUE
        WHERE chave = ? AND suspensa = FALSE
        """;

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setString(1, valorChave);

        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao suspender chave PIX.", e);
    }
	}

	public boolean desbloquearChavePix(String valorChave) {
		String sql = """
        UPDATE chaves_pix
        SET suspensa = FALSE
        WHERE chave = ? AND suspensa = TRUE
        """;

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setString(1, valorChave);

        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao desbloquear chave PIX.", e);
    }
	}

	public List<ChavePix> listarChavesPix(String numeroConta) {
    List<ChavePix> lista = new ArrayList<>();

    String sql = """
        SELECT chave, tipo, suspensa
        FROM chaves_pix
        WHERE conta_numero = ?
        """;

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setString(1, numeroConta);

        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                ChavePix chave = new ChavePix(
                    rs.getString("chave"),
                    rs.getString("tipo")
                );

                if (rs.getBoolean("suspensa")) {
                    chave.suspender();
                }

                lista.add(chave);
            }
        }

        return lista;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao listar chaves PIX.", e);
    }
	}

	public boolean depositar(String numeroConta, double valor) {
    String sql = """
        UPDATE contas
        SET saldo = saldo + ?
        WHERE numero_conta = ? AND bloqueada = FALSE
        """;

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setDouble(1, valor);
        stmt.setString(2, numeroConta);

        return stmt.executeUpdate() > 0;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao realizar depósito.", e);
    }
	}

	public boolean bloquearConta(String numeroConta) {
    	String sql = """
        	UPDATE contas
        	SET bloqueada = TRUE
        	WHERE numero_conta = ?
        	""";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numeroConta);
        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao bloquear conta.", e);
    	}
	}

	public boolean desbloquearConta(String numeroConta) {
    	String sql = """
        	UPDATE contas
        	SET bloqueada = FALSE
        	WHERE numero_conta = ?
        	""";

    	try (Connection conexao = Conexao.getConnection();
        	PreparedStatement stmt = conexao.prepareStatement(sql)) {

        	stmt.setString(1, numeroConta);
        	return stmt.executeUpdate() > 0;

    	} catch (SQLException e) {
        	throw new RuntimeException("Erro ao desbloquear conta.", e);
    	}
	}
}