
package database;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;

public class TestDatabase {

    public static void limparBanco() {
        String sql = """
            TRUNCATE TABLE
                contatos,
                notificacoes,
                historico_atividades,
                historico_logins,
                transacoes,
                chaves_pix,
                contas,
                usuarios
            RESTART IDENTITY CASCADE
        """;

        try (Connection conexao = Conexao.getConnection();
             Statement stmt = conexao.createStatement()) {

            stmt.executeUpdate(sql);

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao limpar banco de testes", e);
        }
    }
}
