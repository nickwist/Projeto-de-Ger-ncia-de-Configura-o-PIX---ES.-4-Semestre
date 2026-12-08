package service;

import static org.junit.jupiter.api.Assertions.*;

import database.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import model.ContaBancaria;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConcorrenciaTest {

	private ContaService contas;
	private TransacaoService transacoes;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		UsuarioService usuarios = new UsuarioService();
		contas = new ContaService();
		transacoes = new TransacaoService();
		Usuario nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
		Usuario duda = usuarios.cadastrar("Duda", "22222222222", "duda@email.com", "85922222222");
		Usuario mara = usuarios.cadastrar("Mara", "33333333333", "mara@email.com", "85933333333");
		contas.criarConta("001-01", nick);
		contas.criarConta("002-02", duda);
		contas.criarConta("003-03", mara);
	}

	@Test
	void duasTransferenciasSimultaneasMaioresQueOSaldoSoUmaPassa() throws Exception {
		contas.depositar("001-01", 3000);

		List<Throwable> falhas = emParalelo(2, i -> transferir("002-02", 2000));

		assertEquals(1, falhas.size());
		assertEquals("Saldo insuficiente.", falhas.get(0).getMessage());
		assertEquals(1000.0, saldo("001-01"), 0.001);
		assertEquals(2000.0, saldo("002-02"), 0.001);
		assertEquals(1, transacoes.getHistoricoTransacoes().size());
	}

	@Test
	void transferenciasSimultaneasDentroDoSaldoSaoTodasAplicadas() throws Exception {
		contas.depositar("001-01", 3000);

		List<Throwable> falhas = emParalelo(5, i -> transferir("002-02", 100));

		assertTrue(falhas.isEmpty(), falhas.toString());
		assertEquals(2500.0, saldo("001-01"), 0.001);
		assertEquals(500.0, saldo("002-02"), 0.001);
		assertEquals(5, transacoes.getHistoricoTransacoes().size());
	}

	@Test
	void saldoNuncaFicaNegativoComVariasTransferenciasSimultaneas() throws Exception {
		contas.depositar("001-01", 300);

		List<Throwable> falhas = emParalelo(5, i -> transferir(i % 2 == 0 ? "002-02" : "003-03", 100));

		assertEquals(2, falhas.size());
		falhas.forEach(f -> assertEquals("Saldo insuficiente.", f.getMessage()));
		assertEquals(0.0, saldo("001-01"), 0.001);
		assertEquals(300.0, saldo("002-02") + saldo("003-03"), 0.001);
		assertEquals(3, transacoes.getHistoricoTransacoes().size());
	}

	@Test
	void limiteDeQuantidadeValeParaTransferenciasSimultaneas() throws Exception {
		contas.depositar("001-01", 3000);

		List<Throwable> falhas = emParalelo(10, i -> transferir("002-02", 10));

		assertEquals(5, falhas.size());
		assertEquals(1, falhas.stream().filter(f -> f instanceof BloqueioSegurancaException).count());
		assertTrue(contas.buscarPorNumero("001-01").orElseThrow().isBloqueada());
		assertEquals(2950.0, saldo("001-01"), 0.001);
		assertEquals(50.0, saldo("002-02"), 0.001);
	}

	@Test
	void transferenciasPorChaveSimultaneasNaoDeixamSaldoNegativo() throws Exception {
		contas.depositar("001-01", 300);
		contas.associarChavePix("001-01", "nick@email.com", "EMAIL");
		contas.associarChavePix("002-02", "duda@email.com", "EMAIL");

		List<Throwable> falhas = emParalelo(10, i -> {
			if (!contas.transferirViaPix("nick@email.com", "duda@email.com", 100)) {
				throw new IllegalStateException("recusada");
			}
		});

		assertEquals(7, falhas.size());
		falhas.forEach(f -> assertEquals("recusada", f.getMessage()));
		assertEquals(0.0, saldo("001-01"), 0.001);
		assertEquals(300.0, saldo("002-02"), 0.001);
	}

	private interface Operacao {
		void executar(int indice);
	}

	private void transferir(String numeroDestino, double valor) {
		ContaBancaria origem = contas.buscarPorNumero("001-01").orElseThrow();
		ContaBancaria destino = contas.buscarPorNumero(numeroDestino).orElseThrow();
		transacoes.execuTransacao(origem, destino, valor);
	}

	private double saldo(String numeroConta) {
		return contas.buscarPorNumero(numeroConta).orElseThrow().getSaldo();
	}

	// dispara todas as operações ao mesmo tempo e devolve as que falharam
	private List<Throwable> emParalelo(int quantidade, Operacao operacao) throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(quantidade);
		CountDownLatch prontas = new CountDownLatch(quantidade);
		CountDownLatch largada = new CountDownLatch(1);
		try {
			List<Future<?>> futuros = new ArrayList<>();
			for (int i = 0; i < quantidade; i++) {
				int indice = i;
				Callable<Void> tarefa = () -> {
					prontas.countDown();
					largada.await();
					operacao.executar(indice);
					return null;
				};
				futuros.add(executor.submit(tarefa));
			}
			assertTrue(prontas.await(10, TimeUnit.SECONDS));
			largada.countDown();

			List<Throwable> falhas = new ArrayList<>();
			for (Future<?> futuro : futuros) {
				try {
					futuro.get(60, TimeUnit.SECONDS);
				} catch (ExecutionException e) {
					falhas.add(e.getCause());
				}
			}
			return falhas;
		} finally {
			executor.shutdownNow();
		}
	}
}
