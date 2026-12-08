package api;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LogsTest {

	@Test
	void cpfMostraSoOsTresPrimeirosEOsDoisUltimosDigitos() {
		assertEquals("123.***.***-00", Logs.mascararCpf("12345678900"));
	}

	@Test
	void cpfNuloOuForaDoTamanhoNaoEhExposto() {
		assertEquals("***", Logs.mascararCpf(null));
		assertEquals("***", Logs.mascararCpf("123"));
		assertEquals("***", Logs.mascararCpf("123.456.789-00"));
	}

	@Test
	void emailMostraSoAPrimeiraLetraEODominio() {
		assertEquals("n***@email.com", Logs.mascararEmail("nick@email.com"));
		assertEquals("***", Logs.mascararEmail("nick"));
		assertEquals("***", Logs.mascararEmail(null));
	}

	@Test
	void telefoneMostraSoOsQuatroUltimosDigitos() {
		assertEquals("(**) *****-4321", Logs.mascararTelefone("85987654321"));
		assertEquals("***", Logs.mascararTelefone("999"));
		assertEquals("***", Logs.mascararTelefone(null));
	}

	@Test
	void chaveEhMascaradaConformeOTipo() {
		assertEquals("123.***.***-00", Logs.mascararChave("CPF", "12345678900"));
		assertEquals("n***@email.com", Logs.mascararChave("EMAIL", "nick@email.com"));
		assertEquals("(**) *****-4321", Logs.mascararChave("TELEFONE", "85987654321"));
		assertEquals("**.***.***/****-99", Logs.mascararChave("CNPJ", "12345678000199"));
		assertEquals("123e4567...", Logs.mascararChave("ALEATORIA", "123e4567-e89b-12d3-a456-426614174000"));
	}

	@Test
	void chaveSemTipoOuValorNaoEhExposta() {
		assertEquals("***", Logs.mascararChave(null, "12345678900"));
		assertEquals("***", Logs.mascararChave("CPF", null));
		assertEquals("***", Logs.mascararChave("CNPJ", "123"));
	}
}
