package database;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import model.ContaBancaria;
import model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.ContaService;
import service.TransacaoService;
import service.UsuarioService;

class AtomicidadeTest {

	// maior valor que cabe em numeric(15,2): qualquer crédito nessa conta falha no banco
	private static final String SALDO_MAXIMO = "9999999999999.99";

	private ContaService contas;
	private TransacaoService transacoes;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		contas = new ContaService();
		transacoes = new TransacaoService();
		Usuario nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		Usuario duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		origem = contas.criarConta("001-01", nick);
		destino = contas.criarConta("002-02", duda);
		contas.depositar("001-01", 1000);
		origem.setSaldo(1000);
	}

	@AfterEach
	void removerFalhaSimulada() {
		executar("DROP TRIGGER IF EXISTS falha_simulada ON transacoes");
		executar("DROP FUNCTION IF EXISTS falhar_de_proposito()");
	}

	@Test
	void falhaAoCreditarODestinoDesfazODebito() {
		executar("UPDATE contas SET saldo = " + SALDO_MAXIMO + " WHERE numero_conta = '002-02'");

		assertThrows(RuntimeException.class, () -> transacoes.execuTransacao(origem, destino, 100));

		assertEquals(1000.0, transacoes.consultarSaldo(origem), 0.001);
		assertEquals(Double.parseDouble(SALDO_MAXIMO), transacoes.consultarSaldo(destino), 0.001);
		assertEquals(1000.0, origem.getSaldo(), 0.001);
		assertTrue(transacoes.getHistoricoTransacoes().isEmpty());
	}

	@Test
	void falhaAoRegistrarATransacaoDesfazOsDoisSaldos() {
		executar("""
			CREATE FUNCTION falhar_de_proposito() RETURNS trigger LANGUAGE plpgsql
			AS $$ BEGIN RAISE EXCEPTION 'falha simulada'; END $$
			""");
		executar("""
			CREATE TRIGGER falha_simulada BEFORE INSERT ON transacoes
			FOR EACH ROW EXECUTE FUNCTION falhar_de_proposito()
			""");

		assertThrows(RuntimeException.class, () -> transacoes.execuTransacao(origem, destino, 100));

		assertEquals(1000.0, transacoes.consultarSaldo(origem), 0.001);
		assertEquals(0.0, transacoes.consultarSaldo(destino), 0.001);
		assertTrue(transacoes.getHistoricoTransacoes().isEmpty());
	}

	@Test
	void transferenciaPorChaveComFalhaNoCreditoDesfazODebito() {
		contas.associarChavePix("001-01", "nick@email.com", "EMAIL");
		contas.associarChavePix("002-02", "duda@email.com", "EMAIL");
		executar("UPDATE contas SET saldo = " + SALDO_MAXIMO + " WHERE numero_conta = '002-02'");

		assertThrows(RuntimeException.class,
			() -> contas.transferirViaPix("nick@email.com", "duda@email.com", 100));

		assertEquals(1000.0, transacoes.consultarSaldo(origem), 0.001);
	}

	@Test
	void transferenciaPorChaveParaChaveInexistenteNaoDebita() {
		contas.associarChavePix("001-01", "nick@email.com", "EMAIL");

		assertFalse(contas.transferirViaPix("nick@email.com", "ninguem@email.com", 100));

		assertEquals(1000.0, transacoes.consultarSaldo(origem), 0.001);
	}

	private void executar(String sql) {
		try (var conexao = Conexao.getConnection();
			var stmt = conexao.createStatement()) {
			stmt.execute(sql);
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}
}
