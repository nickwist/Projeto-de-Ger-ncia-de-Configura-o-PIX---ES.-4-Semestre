package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import java.util.List;
import model.RegistroAtividade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HistoricoServiceTest {

	private HistoricoService historico;
	private int nick;
	private int duda;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		historico = new HistoricoService();
		nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111").getId();
		duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222").getId();
	}

	@Test
	void atividadeRegistradaApareceNoHistorico() {
		historico.registrarAtividade(nick, "LOGIN", "Entrou");
		List<RegistroAtividade> lista = historico.consultarHistorico(nick);
		assertEquals(1, lista.size());
		assertEquals(nick, lista.get(0).getUsuarioId());
		assertEquals("LOGIN", lista.get(0).getTipoAtividade());
		assertEquals("Entrou", lista.get(0).getDescricao());
		assertNotNull(lista.get(0).getDataHora());
		assertTrue(lista.get(0).getId() > 0);
	}

	@Test
	void historicoVemDaAtividadeMaisRecenteParaAMaisAntiga() throws InterruptedException {
		registrarEmSequencia("PRIMEIRA", "SEGUNDA", "TERCEIRA");
		assertEquals(List.of("TERCEIRA", "SEGUNDA", "PRIMEIRA"), tipos(historico.consultarHistorico(nick)));
	}

	@Test
	void listarTodasTrazTodosOsUsuariosEmOrdemDecrescente() throws InterruptedException {
		historico.registrarAtividade(nick, "PRIMEIRA", null);
		Thread.sleep(5);
		historico.registrarAtividade(duda, "SEGUNDA", null);
		assertEquals(List.of("SEGUNDA", "PRIMEIRA"), tipos(historico.listarTodasAtividades()));
	}

	@Test
	void historicoDeUmUsuarioNaoMostraAtividadesDeOutro() {
		historico.registrarAtividade(nick, "LOGIN", "Nick");
		historico.registrarAtividade(duda, "LOGOUT", "Duda");
		assertEquals(List.of("LOGIN"), tipos(historico.consultarHistorico(nick)));
		assertEquals(List.of("LOGOUT"), tipos(historico.consultarHistorico(duda)));
		assertTrue(historico.consultarPorTipo(nick, "LOGOUT").isEmpty());
	}

	@Test
	void consultarPorTipoIgnoraMaiusculasEFiltraOsDemais() {
		historico.registrarAtividade(nick, "LOGIN", null);
		historico.registrarAtividade(nick, "LOGOUT", null);
		assertEquals(List.of("LOGIN"), tipos(historico.consultarPorTipo(nick, "login")));
	}

	@Test
	void consultarPorTipoNuloOuInexistenteRetornaVazio() {
		historico.registrarAtividade(nick, "LOGIN", null);
		assertTrue(historico.consultarPorTipo(nick, null).isEmpty());
		assertTrue(historico.consultarPorTipo(nick, "OUTRO").isEmpty());
	}

	@Test
	void usuarioSemAtividadesOuInexistenteTemHistoricoVazio() {
		assertTrue(historico.consultarHistorico(nick).isEmpty());
		assertTrue(historico.consultarHistorico(999).isEmpty());
	}

	@Test
	void registrarParaUsuarioInexistenteFalha() {
		assertThrows(RuntimeException.class, () -> historico.registrarAtividade(999, "LOGIN", null));
		assertTrue(historico.listarTodasAtividades().isEmpty());
	}

	@Test
	void registrarSemTipoFalha() {
		assertThrows(RuntimeException.class, () -> historico.registrarAtividade(nick, null, "sem tipo"));
		assertTrue(historico.consultarHistorico(nick).isEmpty());
	}

	@Test
	void limparHistoricoSoApagaOUsuarioIndicado() {
		historico.registrarAtividade(nick, "LOGIN", null);
		historico.registrarAtividade(duda, "LOGIN", null);
		historico.limparHistorico(nick);
		assertTrue(historico.consultarHistorico(nick).isEmpty());
		assertEquals(1, historico.consultarHistorico(duda).size());
	}

	private void registrarEmSequencia(String... tipos) throws InterruptedException {
		for (String tipo : tipos) {
			historico.registrarAtividade(nick, tipo, null);
			Thread.sleep(5);
		}
	}

	private List<String> tipos(List<RegistroAtividade> registros) {
		return registros.stream().map(RegistroAtividade::getTipoAtividade).toList();
	}
}
