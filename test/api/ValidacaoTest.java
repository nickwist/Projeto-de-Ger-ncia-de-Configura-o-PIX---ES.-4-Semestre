package api;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class ValidacaoTest {

	@Test
	void textoObrigatorioRemoveEspacosERejeitaVazio() {
		assertEquals("Nick", Validacao.textoObrigatorio("  Nick  ", "nome"));
		assertInvalido("CAMPO_OBRIGATORIO", () -> Validacao.textoObrigatorio(null, "nome"));
		assertInvalido("CAMPO_OBRIGATORIO", () -> Validacao.textoObrigatorio("   ", "nome"));
	}

	@Test
	void cpfAceitaComOuSemPontuacaoEDevolveSoDigitos() {
		assertEquals("12345678900", Validacao.cpf("12345678900"));
		assertEquals("12345678900", Validacao.cpf("123.456.789-00"));
	}

	@Test
	void cpfComQuantidadeErradaDeDigitosEhRejeitado() {
		assertInvalido("CPF_INVALIDO", () -> Validacao.cpf("1234567890"));
		assertInvalido("CPF_INVALIDO", () -> Validacao.cpf("123456789000"));
		assertInvalido("CPF_INVALIDO", () -> Validacao.cpf("abcdefghijk"));
		assertInvalido("CAMPO_OBRIGATORIO", () -> Validacao.cpf(null));
	}

	@Test
	void emailPrecisaTerFormatoValido() {
		assertEquals("nick@email.com", Validacao.email(" nick@email.com "));
		assertInvalido("EMAIL_INVALIDO", () -> Validacao.email("nick@email"));
		assertInvalido("EMAIL_INVALIDO", () -> Validacao.email("ni ck@email.com"));
		assertInvalido("EMAIL_INVALIDO", () -> Validacao.email("a@@email.com"));
	}

	@Test
	void telefonePrecisaTer10Ou11Digitos() {
		assertEquals("85999999999", Validacao.telefone("(85) 99999-9999"));
		assertEquals("8533334444", Validacao.telefone("8533334444"));
		assertInvalido("TELEFONE_INVALIDO", () -> Validacao.telefone("999999999"));
		assertInvalido("TELEFONE_INVALIDO", () -> Validacao.telefone("859999999999"));
	}

	@Test
	void numeroDaContaAceitaDe3A20CaracteresPermitidos() {
		assertEquals("001-01", Validacao.numeroConta("001-01"));
		assertInvalido("NUMERO_CONTA_INVALIDO", () -> Validacao.numeroConta("12"));
		assertInvalido("NUMERO_CONTA_INVALIDO", () -> Validacao.numeroConta("1".repeat(21)));
		assertInvalido("NUMERO_CONTA_INVALIDO", () -> Validacao.numeroConta("001 01"));
	}

	@Test
	void valorPositivoAceitaCentavos() {
		assertEquals(0.01, Validacao.valorPositivo(0.01, "valor"));
		assertEquals(10.55, Validacao.valorPositivo(10.55, "valor"));
	}

	@Test
	void valorNuloZeroNegativoOuNaoFinitoEhRejeitado() {
		assertInvalido("CAMPO_OBRIGATORIO", () -> Validacao.valorPositivo(null, "valor"));
		for (double valor : new double[] {0, -0.01, Double.NaN, Double.POSITIVE_INFINITY}) {
			assertInvalido("VALOR_INVALIDO", () -> Validacao.valorPositivo(valor, "valor"));
		}
	}

	@Test
	void chaveParaBuscaPadronizaEmailTelefoneEChaveAleatoria() {
		assertEquals("nick@email.com", Validacao.chaveParaBusca(" Nick@Email.com "));
		assertEquals("85999999999", Validacao.chaveParaBusca("(85) 99999-9999"));
		assertEquals("abc-def", Validacao.chaveParaBusca("ABC-DEF"));
	}

	@Test
	void inteiroRejeitaTextoNaoNumerico() {
		assertEquals(42, Validacao.inteiro("42", "id"));
		assertInvalido("PARAMETRO_INVALIDO", () -> Validacao.inteiro("4.2", "id"));
		assertInvalido("PARAMETRO_INVALIDO", () -> Validacao.inteiro(null, "id"));
	}

	private void assertInvalido(String codigo, Executable acao) {
		ApiException erro = assertThrows(ApiException.class, acao);
		assertEquals(400, erro.getStatus());
		assertEquals(codigo, erro.getCodigo());
	}
}
