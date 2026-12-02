package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexao {
    private static final String URL = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/banco_pix");
    private static final String USER =
            System.getenv().getOrDefault("DB_USER", "postgres");

    private static final String PASSWORD =
            System.getenv().getOrDefault("DB_PASSWORD", "2008");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
   
    public static void main(String[] args) {
    try (Connection conexao = getConnection()) {
        System.out.println("Conexão com o PostgreSQL estabelecida!");
    } catch (SQLException e) {
        System.out.println("Erro ao conectar com o banco:");
        e.printStackTrace();
    }
}
}

