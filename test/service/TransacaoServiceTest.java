package service;

import static org.junit.jupiter.api.Assertions.*;

import database.Conexao;
import database.TestDatabase;
import service.UsuarioService;
import service.ContaService;
import java.sql.SQLException;

import java.time.LocalDate;
import model.ContaBancaria;
import model.StatusTransacao;
import model.Transacao;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransacaoServiceTest {

	private TransacaoService service;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();

		service = new TransacaoService();

		UsuarioService usuarioService = new UsuarioService();
		ContaService contaService = new ContaService();
		
		Usuario nick = usuarioService.cadastrar(
			"Nick", "11111111111",
			"nick@email.com", "85911111111"
		);

		Usuario duda = usuarioService.cadastrar(
			"Duda", "22222222222",
			"duda@email.com", "85922222222"
		);

		origem = contaService.criarConta("001-01", nick);
    	destino = contaService.criarConta("002-02", duda);

	try (var conexao = Conexao.getConnection();
		var stmt = conexao.prepareStatement (
			"UPDATE contas SET saldo = 3000 WHERE numero_conta = ?")) {

		stmt.setString(1, "001-01");
		stmt.executeUpdate();

		origem.setSaldo(3000);

		} catch (SQLException e) {
		throw new RuntimeException("Erro ao atualizar saldo da conta de origem.", e);
		}
	}

	@Test
	void transferenciaMoveSaldoERegistraNoHistorico() {
		Transacao t = service.execuTransacao(origem, destino, 100);
		assertEquals(StatusTransacao.CONCLUIDA, t.getStatus());
		assertEquals(2900.0, origem.getSaldo(), 0.001);
		assertEquals(100.0, destino.getSaldo(), 0.001);
		assertEquals(1, service.getHistoricoTransacoes().size());
	}

	@Test
	void idsDasTransacoesSaoSequenciais() {
		Transacao a = service.execuTransacao(origem, destino, 10);
		Transacao b = service.execuTransacao(origem, destino, 10);
		assertEquals(1, a.getId());
		assertEquals(2, b.getId());
	}

	@Test
	void valorZeroOuNegativoEhRejeitado() {
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(origem, destino, 0));
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(origem, destino, -10));
	}

	@Test
	void transferenciaDeAte10000EhPermitida() {
		definirSaldoOrigem(20000);
		Transacao t = service.execuTransacao(origem, destino, 10000);
		assertEquals(StatusTransacao.CONCLUIDA, t.getStatus());
		assertFalse(origemBloqueadaNoBanco());
	}

	@Test
	void transferenciaAcimaDe10000EhRecusadaEBloqueiaAConta() {
		definirSaldoOrigem(20000);
		assertThrows(BloqueioSegurancaException.class, () -> service.execuTransacao(origem, destino, 10000.01));

		assertTrue(origemBloqueadaNoBanco());
		assertTrue(origem.isBloqueada());
		assertEquals(20000.0, service.consultarSaldo(origem), 0.001);
		assertTrue(service.getHistoricoTransacoes().isEmpty());

		// depois do bloqueio, nenhuma transferência passa
		assertThrows(IllegalStateException.class, () -> service.execuTransacao(origem, destino, 10));
	}

	@Test
	void somaDosUltimos60MinutosAcimaDe10000Bloqueia() {
		definirSaldoOrigem(20000);
		service.execuTransacao(origem, destino, 6000);
		service.execuTransacao(origem, destino, 4000); // soma exatamente 10000: permitido

		assertThrows(BloqueioSegurancaException.class, () -> service.execuTransacao(origem, destino, 0.01));
		assertTrue(origemBloqueadaNoBanco());
		assertEquals(2, service.getHistoricoTransacoes().size());
		assertEquals(10000.0, service.consultarSaldo(origem), 0.001);
	}

	@Test
	void transferenciasEstornadasContamNaSoma() {
		definirSaldoOrigem(20000);
		Transacao t = service.execuTransacao(origem, destino, 6000);
		assertTrue(service.estornarTransacao(t.getId()));

		assertThrows(BloqueioSegurancaException.class, () -> service.execuTransacao(origem, destino, 4000.01));
		assertTrue(origemBloqueadaNoBanco());
	}

	@Test
	void transferenciasCanceladasOuPendentesNaoContam() {
		inserirTransacao("001-01", "002-02", 9000, "CANCELADA", 5);
		inserirTransacao("001-01", "002-02", 9000, "PENDENTE", 5);

		service.execuTransacao(origem, destino, 2000);
		assertFalse(origemBloqueadaNoBanco());
	}

	@Test
	void transferenciasRecebidasNaoContam() {
		inserirTransacao("002-02", "001-01", 9000, "CONCLUIDA", 5);

		service.execuTransacao(origem, destino, 2000);
		assertFalse(origemBloqueadaNoBanco());
	}

	@Test
	void transferenciasComMaisDe60MinutosNaoContamNaSoma() {
		inserirTransacao("001-01", "002-02", 9000, "CONCLUIDA", 61);

		service.execuTransacao(origem, destino, 2000);
		assertFalse(origemBloqueadaNoBanco());
	}

	@Test
	void maisDe5TransferenciasEm2MinutosBloqueia() {
		for (int i = 0; i < 5; i++) {
			service.execuTransacao(origem, destino, 10);
		}

		assertThrows(BloqueioSegurancaException.class, () -> service.execuTransacao(origem, destino, 10));
		assertTrue(origemBloqueadaNoBanco());
		assertEquals(5, service.getHistoricoTransacoes().size());
		assertEquals(2950.0, service.consultarSaldo(origem), 0.001);
	}

	@Test
	void transferenciasComMaisDe2MinutosNaoContamNaQuantidade() {
		for (int i = 0; i < 5; i++) {
			inserirTransacao("001-01", "002-02", 10, "CONCLUIDA", 3);
		}

		service.execuTransacao(origem, destino, 10);
		assertFalse(origemBloqueadaNoBanco());
	}

	@Test
	void saldoInsuficienteEhRejeitadoESemEfeito() {
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(destino, origem, 10));
		assertEquals(3000.0, origem.getSaldo(), 0.001);
		assertTrue(service.getHistoricoTransacoes().isEmpty());
	}

	@Test
	void contaNaoPodeTransferirParaSiMesma() {
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(origem, origem, 10));
	}

	@Test
	void contasNulasSaoRejeitadas() {
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(null, destino, 10));
		assertThrows(IllegalArgumentException.class, () -> service.execuTransacao(origem, null, 10));
	}

	@Test
	void contaBloqueadaNaoMovimenta() {
		try (var conexao = Conexao.getConnection();
		var stmt = conexao.prepareStatement(
			"UPDATE contas SET bloqueada = TRUE WHERE numero_conta = ?")) {

			stmt.setString(1, "002-02");
			stmt.executeUpdate();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}

		destino.bloquearConta();
		assertThrows(IllegalStateException.class, () -> service.execuTransacao(origem, destino, 10));
		assertEquals(3000.0, origem.getSaldo(), 0.001);
	}

	@Test
	void consultarSaldoRetornaOSaldoDaConta() {
		assertEquals(3000.0, service.consultarSaldo(origem), 0.001);
		assertThrows(IllegalArgumentException.class, () -> service.consultarSaldo(null));
	}

	@Test
	void estornoDevolveOValorEMarcaComoEstornada() {
		Transacao t = service.execuTransacao(origem, destino, 100);
		assertTrue(service.estornarTransacao(t.getId()));
		assertEquals(StatusTransacao.ESTORNADA, service.buscarPorId(t.getId()).getStatus());
		assertEquals(3000.0, service.consultarSaldo(origem), 0.001);
		assertEquals(0.0, service.consultarSaldo(destino), 0.001);
	}

	@Test
	void naoEstornaDuasVezesNemTransacaoInexistente() {
		Transacao t = service.execuTransacao(origem, destino, 100);
		assertTrue(service.estornarTransacao(t.getId()));
		assertFalse(service.estornarTransacao(t.getId()));
		assertFalse(service.estornarTransacao(99));
	}

	@Test
	void naoEstornaSeODestinoJaGastouOValor() {
		Transacao t = service.execuTransacao(origem, destino, 100);

		try (var conexao = Conexao.getConnection();
			var stmt = conexao.prepareStatement(
				"UPDATE contas SET saldo = 0 WHERE numero_conta = ?")) {

			stmt.setString(1, "002-02");
			stmt.executeUpdate();
			destino.setSaldo(0);

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}

		assertFalse(service.estornarTransacao(t.getId()));
		assertEquals(StatusTransacao.CONCLUIDA, t.getStatus());
	}

	@Test
	void transacaoConcluidaNaoPodeSerCancelada() {
		Transacao t = service.execuTransacao(origem, destino, 100);
		assertFalse(service.cancelarTransacao(t.getId()));
	}

	@Test
	void filtrarPorDataSoTraTransacoesDaquelaData() {
		service.execuTransacao(origem, destino, 10);
		assertEquals(1, service.filtrarPorData(LocalDate.now()).size());
		assertEquals(0, service.filtrarPorData(LocalDate.now().minusDays(1)).size());
		assertThrows(IllegalArgumentException.class, () -> service.filtrarPorData(null));
	}

	@Test
	void relatorioPorPeriodoValidaAsDatas() {
		service.execuTransacao(origem, destino, 10);
		LocalDate hoje = LocalDate.now();
		assertEquals(1, service.gerarRelatorioPorPeriodo(hoje, hoje).size());
		assertThrows(IllegalArgumentException.class, () -> service.gerarRelatorioPorPeriodo(hoje.plusDays(1), hoje));
		assertThrows(IllegalArgumentException.class, () -> service.gerarRelatorioPorPeriodo(null, hoje));
	}

	@Test
	void relatorioPorUsuarioIncluiQuemEnviouEQuemRecebeu() {
		service.execuTransacao(origem, destino, 10);
		assertEquals(1, service.gerarRelatorioPorUsuario(1).size());
		assertEquals(1, service.gerarRelatorioPorUsuario(2).size());
		assertEquals(0, service.gerarRelatorioPorUsuario(99).size());
	}

	// ---------- auxiliares ----------

	private void definirSaldoOrigem(double saldo) {
		try (var conexao = Conexao.getConnection();
			var stmt = conexao.prepareStatement("UPDATE contas SET saldo = ? WHERE numero_conta = '001-01'")) {
			stmt.setDouble(1, saldo);
			stmt.executeUpdate();
			origem.setSaldo(saldo);
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	private boolean origemBloqueadaNoBanco() {
		try (var conexao = Conexao.getConnection();
			var stmt = conexao.prepareStatement("SELECT bloqueada FROM contas WHERE numero_conta = '001-01'");
			var rs = stmt.executeQuery()) {
			rs.next();
			return rs.getBoolean("bloqueada");
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// grava uma transação direto no banco, com data_hora de alguns minutos atrás
	private void inserirTransacao(String contaOrigem, String contaDestino, double valor, String status, int minutosAtras) {
		String sql = """
			INSERT INTO transacoes (conta_origem, conta_destino, valor, tipo, status, data_hora)
			VALUES (?, ?, ?, 'PIX', ?, LOCALTIMESTAMP - make_interval(mins => ?))
			""";
		try (var conexao = Conexao.getConnection();
			var stmt = conexao.prepareStatement(sql)) {
			stmt.setString(1, contaOrigem);
			stmt.setString(2, contaDestino);
			stmt.setDouble(3, valor);
			stmt.setString(4, status);
			stmt.setInt(5, minutosAtras);
			stmt.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}
}