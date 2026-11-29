package service;

import static org.junit.jupiter.api.Assertions.*;

import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import database.TestDatabase;

class AutenticacaoServiceTest {

	private UsuarioService usuarios;
	private AutenticacaoService auth;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		usuarios = new UsuarioService();
		auth = new AutenticacaoService(usuarios);
		usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111", "segredo");
	}

	@Test
	void loginComCpfESenhaCorretosFunciona() {
		assertTrue(auth.login("11111111111", "segredo").isPresent());
		assertTrue(auth.estaAutenticado());
		assertEquals("Nick", auth.getUsuarioLogado().get().getNome());
	}

	@Test
	void loginComEmailESenhaCorretosFunciona() {
		assertTrue(auth.login("nick@email.com", "segredo").isPresent());
		assertTrue(auth.estaAutenticado());
	}

	@Test
	void senhaErradaNaoAutentica() {
		assertTrue(auth.login("11111111111", "errada").isEmpty());
		assertFalse(auth.estaAutenticado());
		assertTrue(auth.getUsuarioLogado().isEmpty());
	}

	@Test
	void usuarioInexistenteNaoAutentica() {
		assertTrue(auth.login("99999999999", "segredo").isEmpty());
		assertFalse(auth.estaAutenticado());
	}

	@Test
	void senhaNulaNaoAutentica() {
		assertTrue(auth.login("11111111111", null).isEmpty());
		assertFalse(auth.estaAutenticado());
	}

	@Test
	void logoutLimpaOUsuarioLogado() {
		auth.login("11111111111", "segredo");
		auth.logout();
		assertFalse(auth.estaAutenticado());
		assertTrue(auth.getUsuarioLogado().isEmpty());
	}

	@Test
	void historicoRegistraTentativasComSucessoEFalha() {
		auth.login("11111111111", "errada");
		auth.login("11111111111", "segredo");
		assertEquals(2, auth.getHistoricoLogins().size());
	}

	@Test
	void falhaDepoisDeLoginNaoDeslogaQuemJaEstavaLogado() {
		auth.login("11111111111", "segredo");
		auth.login("11111111111", "errada");
		assertTrue(auth.estaAutenticado());
	}
}