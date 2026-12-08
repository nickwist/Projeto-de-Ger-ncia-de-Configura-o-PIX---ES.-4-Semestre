package database;

import static org.junit.jupiter.api.Assertions.*;

import java.util.NoSuchElementException;
import model.ContaBancaria;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.ContaService;
import service.ContatoService;
import service.HistoricoService;
import service.LocalizacaoService;
import service.Notificacao;
import service.TransacaoService;
import service.UsuarioService;

class PersistenciaTest {

	private Usuario nick;
	private Usuario duda;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		ContaService contas = new ContaService();
		nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		origem = contas.criarConta("001-01", nick);
		destino = contas.criarConta("002-02", duda);
		contas.depositar("001-01", 1000);
	}

	@Test
	void usuarioContinuaVisivelEmNovaInstancia() {
		assertEquals("Nick", new UsuarioService().buscarPorId(nick.getId()).orElseThrow().getNome());
	}

	@Test
	void contaSaldoEChaveContinuamVisiveisEmNovaInstancia() {
		assertTrue(new ContaService().associarChavePix("001-01", "nick@email.com", "EMAIL"));
		ContaBancaria conta = new ContaService().buscarPorNumero("001-01").orElseThrow();
		assertEquals(1000.0, conta.getSaldo(), 0.001);
		assertEquals(1, conta.getChavesPix().size());
	}

	@Test
	void transacaoContinuaVisivelEmNovaInstancia() {
		int id = new TransacaoService().execuTransacao(origem, destino, 100).getId();
		assertEquals(100.0, new TransacaoService().buscarPorId(id).getValor(), 0.001);
	}

	@Test
	void contatoContinuaVisivelEmNovaInstancia() {
		new ContatoService().adicionarContato(nick, duda);
		assertEquals(1, new ContatoService().listarContatos(nick).size());
	}

	@Test
	void atividadeContinuaVisivelEmNovaInstancia() {
		new HistoricoService().registrarAtividade(nick.getId(), "LOGIN", "Entrou");
		assertEquals(1, new HistoricoService().consultarHistorico(nick.getId()).size());
	}

	@Test
	void notificacaoContinuaVisivelEmNovaInstancia() {
		new Notificacao().notificarUsuario(new TransacaoService().execuTransacao(origem, destino, 100), nick);
		assertEquals(1, new Notificacao().listarNotificacoes(nick).size());
	}

	@Test
	void localizacaoFicaSoEmMemoriaDaInstancia() {
		TransacaoService transacoes = new TransacaoService();
		int id = transacoes.execuTransacao(origem, destino, 100).getId();
		new LocalizacaoService(transacoes).registrarLocalizacao(id, 10, 20);
		assertThrows(NoSuchElementException.class,
			() -> new LocalizacaoService(transacoes).consultarLocalizacao(id));
	}
}
