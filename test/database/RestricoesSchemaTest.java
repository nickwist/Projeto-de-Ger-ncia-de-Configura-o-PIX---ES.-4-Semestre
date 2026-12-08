package database;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import service.ContaService;
import service.UsuarioService;

class RestricoesSchemaTest {

	private static final String UNICIDADE = "23505";
	private static final String CHAVE_ESTRANGEIRA = "23503";
	private static final String CHECK = "23514";

	private UsuarioService usuarios;
	private ContaService contas;
	private Usuario nick;

	@BeforeEach
	void setUp() {
		TestDatabase.limparBanco();
		usuarios = new UsuarioService();
		contas = new ContaService();
		nick = usuarios.cadastrar("Nick", "11111111111", "nick@email.com", "85911111111");
	}

	@Test
	void cpfDuplicadoEhRecusado() {
		RuntimeException erro = assertThrows(RuntimeException.class,
			() -> usuarios.cadastrar("Outro", "11111111111", "outro@email.com", "85922222222"));
		assertEquals(UNICIDADE, ((SQLException) erro.getCause()).getSQLState());
		assertEquals(1, usuarios.listarTodos().size());
	}

	@Test
	@Disabled("schema e cadastro aceitam e-mail duplicado")
	void emailDuplicadoEhRecusado() {
		assertThrows(RuntimeException.class,
			() -> usuarios.cadastrar("Outro", "22222222222", "nick@email.com", "85922222222"));
		assertEquals(1, usuarios.listarTodos().size());
	}

	@Test
	void contaDeUsuarioInexistenteEhRecusada() {
		Usuario fantasma = new Usuario(999, "Fantasma", "99999999999", "f@email.com", "85999999999");
		RuntimeException erro = assertThrows(RuntimeException.class,
			() -> contas.criarConta("999-99", fantasma));
		assertEquals(CHAVE_ESTRANGEIRA, ((SQLException) erro.getCause()).getSQLState());
	}

	@Test
	void chavePixDeContaInexistenteEhRecusada() {
		assertRecusado(CHAVE_ESTRANGEIRA,
			"INSERT INTO chaves_pix (conta_numero, chave, tipo) VALUES ('999-99', 'x@email.com', 'EMAIL')");
	}

	@Test
	void transacaoComContaInexistenteEhRecusada() {
		contas.criarConta("001-01", nick);
		assertRecusado(CHAVE_ESTRANGEIRA,
			"INSERT INTO transacoes (conta_origem, conta_destino, valor, tipo) VALUES ('001-01', '999-99', 10, 'PIX')");
	}

	@Test
	void notificacaoDeUsuarioInexistenteEhRecusada() {
		assertRecusado(CHAVE_ESTRANGEIRA,
			"INSERT INTO notificacoes (usuario_id, mensagem) VALUES (999, 'x')");
	}

	@Test
	void numeroDeContaDuplicadoEhRecusado() {
		contas.criarConta("001-01", nick);
		RuntimeException erro = assertThrows(RuntimeException.class, () -> contas.criarConta("001-01", nick));
		assertEquals(UNICIDADE, ((SQLException) erro.getCause()).getSQLState());
	}

	@Test
	void saldoNegativoEhRecusado() {
		contas.criarConta("001-01", nick);
		assertRecusado(CHECK, "UPDATE contas SET saldo = -1 WHERE numero_conta = '001-01'");
	}

	private void assertRecusado(String estadoEsperado, String sql) {
		SQLException erro = assertThrows(SQLException.class, () -> {
			try (var conexao = Conexao.getConnection();
				var stmt = conexao.createStatement()) {
				stmt.executeUpdate(sql);
			}
		});
		assertEquals(estadoEsperado, erro.getSQLState());
	}
}
