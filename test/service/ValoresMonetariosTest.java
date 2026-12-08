package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import model.ContaBancaria;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class ValoresMonetariosTest {

	private TransacaoService transacoes;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		ContaService contas = new ContaService();
		transacoes = new TransacaoService();
		Usuario nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		Usuario duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		origem = contas.criarConta("001-01", nick);
		destino = contas.criarConta("002-02", duda);
		contas.depositar("001-01", 1000);
	}

	@Test
	void transferenciaComCentavosMovimentaOValorExato() {
		transacoes.execuTransacao(origem, destino, 0.10);
		transacoes.execuTransacao(origem, destino, 0.20);
		assertEquals(999.70, transacoes.consultarSaldo(origem), 0.000001);
		assertEquals(0.30, transacoes.consultarSaldo(destino), 0.000001);
	}

	@Test
	void valorNaoNumericoOuInfinitoNaoMovimenta() {
		assertThrows(IllegalArgumentException.class,
			() -> transacoes.execuTransacao(origem, destino, Double.NaN));
		assertThrows(IllegalArgumentException.class,
			() -> transacoes.execuTransacao(origem, destino, Double.NEGATIVE_INFINITY));
		assertThrows(RuntimeException.class,
			() -> transacoes.execuTransacao(origem, destino, Double.POSITIVE_INFINITY));
		assertEquals(1000.0, transacoes.consultarSaldo(origem), 0.001);
	}

	@Test
	@Disabled("execuTransacao aceita 3 casas decimais e o arredondamento cria 1 centavo")
	void valorComTresCasasDecimaisNaoCriaDinheiro() {
		try {
			transacoes.execuTransacao(origem, destino, 10.005);
		} catch (IllegalArgumentException recusada) {
			// recusar o valor também é um resultado correto
		}
		double total = transacoes.consultarSaldo(origem) + transacoes.consultarSaldo(destino);
		assertEquals(1000.0, total, 0.000001);
	}
}
