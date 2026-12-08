package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import java.util.NoSuchElementException;
import model.ContaBancaria;
import model.Localizacao;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LocalizacaoServiceTest {

	private LocalizacaoService localizacoes;
	private int primeira;
	private int segunda;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		ContaService contas = new ContaService();
		TransacaoService transacoes = new TransacaoService();
		localizacoes = new LocalizacaoService(transacoes);
		Usuario nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		Usuario duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		ContaBancaria origem = contas.criarConta("001-01", nick);
		ContaBancaria destino = contas.criarConta("002-02", duda);
		contas.depositar("001-01", 1000);
		primeira = transacoes.execuTransacao(origem, destino, 10).getId();
		segunda = transacoes.execuTransacao(origem, destino, 20).getId();
	}

	@Test
	void localizacaoRegistradaPodeSerConsultada() {
		localizacoes.registrarLocalizacao(primeira, -3.73, -38.52);
		Localizacao localizacao = localizacoes.consultarLocalizacao(primeira);
		assertEquals(primeira, localizacao.getTransacaoId());
		assertEquals(-3.73, localizacao.getLatitude());
		assertEquals(-38.52, localizacao.getLongitude());
	}

	@Test
	void cadaTransacaoTemASuaLocalizacao() {
		localizacoes.registrarLocalizacao(primeira, 10, 20);
		localizacoes.registrarLocalizacao(segunda, 30, 40);
		assertEquals(10, localizacoes.consultarLocalizacao(primeira).getLatitude());
		assertEquals(30, localizacoes.consultarLocalizacao(segunda).getLatitude());
	}

	@Test
	void coordenadasNosLimitesSaoAceitas() {
		localizacoes.registrarLocalizacao(primeira, -90, -180);
		localizacoes.registrarLocalizacao(segunda, 90, 180);
		assertEquals(-180, localizacoes.consultarLocalizacao(primeira).getLongitude());
		assertEquals(90, localizacoes.consultarLocalizacao(segunda).getLatitude());
	}

	@Test
	void latitudeInvalidaEhRejeitada() {
		for (double latitude : new double[] {-90.01, 90.01, Double.NaN, Double.POSITIVE_INFINITY}) {
			assertThrows(IllegalArgumentException.class,
				() -> localizacoes.registrarLocalizacao(primeira, latitude, 0));
		}
	}

	@Test
	void longitudeInvalidaEhRejeitada() {
		for (double longitude : new double[] {-180.01, 180.01, Double.NaN, Double.NEGATIVE_INFINITY}) {
			assertThrows(IllegalArgumentException.class,
				() -> localizacoes.registrarLocalizacao(primeira, 0, longitude));
		}
	}

	@Test
	void idDeTransacaoZeroOuNegativoEhRejeitado() {
		assertThrows(IllegalArgumentException.class, () -> localizacoes.registrarLocalizacao(0, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> localizacoes.registrarLocalizacao(-1, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> localizacoes.consultarLocalizacao(0));
		assertThrows(IllegalArgumentException.class, () -> localizacoes.consultarLocalizacao(-1));
	}

	@Test
	void transacaoInexistenteNaoRecebeLocalizacao() {
		assertThrows(NoSuchElementException.class, () -> localizacoes.registrarLocalizacao(999, 0, 0));
	}

	@Test
	void naoRegistraDuasVezesEMantemAPrimeira() {
		localizacoes.registrarLocalizacao(primeira, 10, 20);
		assertThrows(IllegalStateException.class, () -> localizacoes.registrarLocalizacao(primeira, 30, 40));
		assertEquals(10, localizacoes.consultarLocalizacao(primeira).getLatitude());
	}

	@Test
	void consultarTransacaoSemLocalizacaoLancaExcecao() {
		localizacoes.registrarLocalizacao(primeira, 10, 20);
		assertThrows(NoSuchElementException.class, () -> localizacoes.consultarLocalizacao(segunda));
	}
}
