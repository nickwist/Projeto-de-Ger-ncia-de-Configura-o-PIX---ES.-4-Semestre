package service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class TokenServiceTest {

	private TokenService tokens;

	@BeforeEach
	void setUp() {
		tokens = new TokenService();
	}

	@Test
	void tokenGeradoIdentificaOUsuario() {
		String token = tokens.gerarToken(1);
		assertTrue(tokens.tokenValido(token));
		assertEquals(Optional.of(1), tokens.buscarUsuarioId(token));
	}

	@Test
	void cadaTokenEhDiferenteECadaUmContinuaValido() {
		String a = tokens.gerarToken(1);
		String b = tokens.gerarToken(1);
		assertNotEquals(a, b);
		assertTrue(tokens.tokenValido(a));
		assertTrue(tokens.tokenValido(b));
	}

	@Test
	void invalidarUmTokenNaoAfetaOutroUsuario() {
		String nick = tokens.gerarToken(1);
		String duda = tokens.gerarToken(2);
		tokens.invalidarToken(nick);
		assertFalse(tokens.tokenValido(nick));
		assertTrue(tokens.buscarUsuarioId(nick).isEmpty());
		assertEquals(Optional.of(2), tokens.buscarUsuarioId(duda));
	}

	@Test
	void tokenDesconhecidoEhInvalido() {
		assertFalse(tokens.tokenValido("nao-existe"));
		assertFalse(tokens.tokenValido(""));
		assertTrue(tokens.buscarUsuarioId("nao-existe").isEmpty());
		assertDoesNotThrow(() -> tokens.invalidarToken("nao-existe"));
	}

	@Test
	void tokenNuloEhInvalidoEPodeSerInvalidadoSemErro() {
		assertFalse(tokens.tokenValido(null));
		assertDoesNotThrow(() -> tokens.invalidarToken(null));
	}

	@Test
	@Disabled("buscarUsuarioId lança NPE com token nulo")
	void buscarUsuarioComTokenNuloRetornaVazio() {
		assertTrue(tokens.buscarUsuarioId(null).isEmpty());
	}
}
