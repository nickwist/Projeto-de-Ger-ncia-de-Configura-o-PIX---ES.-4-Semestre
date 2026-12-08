package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import java.util.List;
import model.Contato;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ContatoServiceTest {

	private UsuarioService usuarios;
	private ContatoService contatos;
	private Usuario nick;
	private Usuario duda;
	private Usuario mara;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		usuarios = new UsuarioService();
		contatos = new ContatoService();
		nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		mara = usuarios.cadastrar("Mara", "33333333333", "mara@email.com", "85933333333");
	}

	@Test
	void adicionarContatoFuncionaEApareceNaLista() {
		assertTrue(contatos.adicionarContato(nick, duda));
		List<Contato> lista = contatos.listarContatos(nick);
		assertEquals(1, lista.size());
		assertEquals("Duda", lista.get(0).getUsuario().getNome());
	}

	@Test
	void naoPodeAdicionarASiMesmoComoContato() {
		assertFalse(contatos.adicionarContato(nick, nick));
		assertTrue(contatos.listarContatos(nick).isEmpty());
	}

	@Test
	void naoPodeAdicionarOMesmoContatoDuasVezes() {
		assertTrue(contatos.adicionarContato(nick, duda));
		assertFalse(contatos.adicionarContato(nick, duda));
		assertEquals(1, contatos.listarContatos(nick).size());
	}

	@Test
	void adicionarComUsuarioNuloRetornaFalse() {
		assertFalse(contatos.adicionarContato(null, duda));
		assertFalse(contatos.adicionarContato(nick, null));
	}

	@Test
	void contatoNaoEhReciproco() {
		contatos.adicionarContato(nick, duda);
		assertTrue(contatos.listarContatos(duda).isEmpty());
	}

	@Test
	void listaVaziaParaQuemNaoTemContatos() {
		assertTrue(contatos.listarContatos(nick).isEmpty());
	}

	@Test
	void listarComDonoNuloRetornaListaVazia() {
		assertTrue(contatos.listarContatos(null).isEmpty());
	}

	@Test
	void listaVemOrdenadaPeloIdDoContato() {
		contatos.adicionarContato(nick, mara);
		contatos.adicionarContato(nick, duda);
		List<Contato> lista = contatos.listarContatos(nick);
		assertEquals(2, lista.size());
		assertEquals("Duda", lista.get(0).getUsuario().getNome());
		assertEquals("Mara", lista.get(1).getUsuario().getNome());
	}

	@Test
	void removerContatoTiraDaLista() {
		contatos.adicionarContato(nick, duda);
		assertTrue(contatos.removerContato(nick, duda.getId()));
		assertTrue(contatos.listarContatos(nick).isEmpty());
	}

	@Test
	void removerContatoQueNaoExisteRetornaFalse() {
		assertFalse(contatos.removerContato(nick, duda.getId()));
	}

	@Test
	void removerComDonoNuloRetornaFalse() {
		assertFalse(contatos.removerContato(null, duda.getId()));
	}

	@Test
	void removerSoAfetaOContatoIndicado() {
		contatos.adicionarContato(nick, duda);
		contatos.adicionarContato(nick, mara);
		contatos.removerContato(nick, duda.getId());
		List<Contato> lista = contatos.listarContatos(nick);
		assertEquals(1, lista.size());
		assertEquals("Mara", lista.get(0).getUsuario().getNome());
	}

	@Test
	void contatoComUsuarioNuloLancaExcecao() {
		assertThrows(IllegalArgumentException.class, () -> new Contato(null));
	}
}