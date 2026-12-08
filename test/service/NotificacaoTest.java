package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import java.time.LocalDateTime;
import java.util.List;
import model.ContaBancaria;
import model.StatusTransacao;
import model.Transacao;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificacaoTest {

	private Notificacao notificacao;
	private Usuario nick;
	private Usuario duda;
	private Usuario mara;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		notificacao = new Notificacao();
		nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		mara = usuarios.cadastrar("Mara", "33333333333", "mara@email.com", "85933333333");
		origem = new ContaBancaria("001-01", nick);
		destino = new ContaBancaria("002-02", duda);
	}

	@Test
	void remetenteRecebeNotificacaoDePixEnviado() {
		notificacao.notificarUsuario(transacao(7, StatusTransacao.CONCLUIDA), nick);
		List<String> lista = notificacao.listarNotificacoes(nick);
		assertEquals(1, lista.size());
		assertTrue(lista.get(0).startsWith("PIX ENVIADO: Olá Nick!"));
		assertTrue(lista.get(0).contains("Status: CONCLUIDA. ID: 7."));
		assertTrue(lista.get(0).matches(".*R\\$ 100[.,]00.*"));
	}

	@Test
	void destinatarioRecebeNotificacaoDePixRecebido() {
		notificacao.notificarUsuario(transacao(7, StatusTransacao.CONCLUIDA), duda);
		List<String> lista = notificacao.listarNotificacoes(duda);
		assertEquals(1, lista.size());
		assertTrue(lista.get(0).startsWith("PIX RECEBIDO: Olá Duda!"));
	}

	@Test
	void usuarioForaDaTransacaoNaoEhNotificado() {
		notificacao.notificarUsuario(transacao(7, StatusTransacao.CONCLUIDA), mara);
		assertTrue(notificacao.listarNotificacoes(mara).isEmpty());
	}

	@Test
	void notificarUmUsuarioNaoNotificaOOutro() {
		notificacao.notificarUsuario(transacao(7, StatusTransacao.CONCLUIDA), nick);
		assertTrue(notificacao.listarNotificacoes(duda).isEmpty());
	}

	@Test
	void notificarComTransacaoOuUsuarioNuloLancaExcecao() {
		assertThrows(IllegalArgumentException.class, () -> notificacao.notificarUsuario(null, nick));
		assertThrows(IllegalArgumentException.class,
			() -> notificacao.notificarUsuario(transacao(1, StatusTransacao.CONCLUIDA), null));
	}

	@Test
	void estornoNotificaRemetenteEDestinatario() {
		notificacao.notificarEstorno(transacao(9, StatusTransacao.ESTORNADA));
		List<String> deNick = notificacao.listarNotificacoes(nick);
		List<String> deDuda = notificacao.listarNotificacoes(duda);
		assertEquals(1, deNick.size());
		assertEquals(1, deDuda.size());
		assertTrue(deNick.get(0).contains("O PIX enviado"));
		assertTrue(deDuda.get(0).contains("O PIX recebido"));
		assertTrue(notificacao.listarNotificacoes(mara).isEmpty());
	}

	@Test
	void estornoDeTransacaoNaoEstornadaEhRejeitado() {
		assertThrows(IllegalArgumentException.class,
			() -> notificacao.notificarEstorno(transacao(1, StatusTransacao.CONCLUIDA)));
		assertTrue(notificacao.listarNotificacoes(nick).isEmpty());
		assertTrue(notificacao.listarNotificacoes(duda).isEmpty());
	}

	@Test
	void estornoDeTransacaoNulaLancaExcecao() {
		assertThrows(IllegalArgumentException.class, () -> notificacao.notificarEstorno(null));
	}

	@Test
	void listaVemDaNotificacaoMaisRecenteParaAMaisAntiga() throws InterruptedException {
		notificacao.notificarUsuario(transacao(1, StatusTransacao.CONCLUIDA), nick);
		Thread.sleep(5);
		notificacao.notificarUsuario(transacao(2, StatusTransacao.CONCLUIDA), nick);
		List<String> lista = notificacao.listarNotificacoes(nick);
		assertEquals(2, lista.size());
		assertTrue(lista.get(0).endsWith("ID: 2."));
		assertTrue(lista.get(1).endsWith("ID: 1."));
	}

	@Test
	void listarComUsuarioNuloRetornaListaVazia() {
		assertTrue(notificacao.listarNotificacoes(null).isEmpty());
	}

	private Transacao transacao(int id, StatusTransacao status) {
		return new Transacao(id, origem, destino, 100, status, LocalDateTime.now());
	}
}
