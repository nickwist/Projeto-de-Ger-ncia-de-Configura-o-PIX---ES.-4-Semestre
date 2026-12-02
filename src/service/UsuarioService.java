package service;

import model.Usuario;
import database.Conexao;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioService {
    private final String SQL_CADASTRO = """
        INSERT INTO usuarios (nome, cpf, email, telefone, senha_hash) 
        VALUES (?, ?, ?, ?, ?)
        RETURNING id
    """;

    public Usuario cadastrar(String nome, String cpf, String email, String telefone) {
        return cadastrar(nome, cpf, email, telefone, "123456");
    }

    // novo metodo com senha
    public Usuario cadastrar(String nome, String cpf, String email, String telefone, String senha) {
        
        Usuario novoUsuario = new Usuario(0, nome, cpf, email, telefone, senha, false);
        
        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(SQL_CADASTRO)) {

                stmt.setString(1, nome);
                stmt.setString(2, cpf);
                stmt.setString(3, email);
                stmt.setString(4, telefone);
                stmt.setString(5, novoUsuario.getSenhaHash());

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        novoUsuario.setId(rs.getInt("id"));
                    } 
                } 
            
                return novoUsuario;
            
    }   catch (SQLException e) {
            throw new RuntimeException("Erro ao cadastrar usuário", e);
        }
    }

    public Optional<Usuario> buscarPorId(int id) {
         String sql = "SELECT * FROM usuarios WHERE id = ? AND ativo = TRUE";

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setInt(1, id);

        try (ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                Usuario usuario = new Usuario(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("cpf"),
                    rs.getString("email"),
                    rs.getString("telefone"),
                    rs.getString("senha_hash"),
                    true,
                    rs.getBoolean("ativo")
                );

                return Optional.of(usuario);
            }
        }

        return Optional.empty();

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao buscar usuário por ID.", e);
    }
    }

    public Optional<Usuario> buscarPorCpfOuEmail(String login) {
        
    String sql = "SELECT * FROM usuarios WHERE (cpf = ? OR LOWER(email) = LOWER(?)) AND ativo = TRUE";

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql)) {

        stmt.setString(1, login);
        stmt.setString(2, login);

        try (ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                Usuario usuario = new Usuario(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("cpf"),
                    rs.getString("email"),
                    rs.getString("telefone"),
                    rs.getString("senha_hash"),
                    true,
                    rs.getBoolean("ativo")
                );

                return Optional.of(usuario);
            }
        }

        return Optional.empty();

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao buscar usuário.", e);
    }
    
    }

    public boolean atualizar(int id, String nome, String email, String telefone) {
        System.out.println("ENTROU NO ATUALIZAR DO USUARIOSERVICE");
        
        String sql = "UPDATE usuarios SET nome = ?, email = ?, telefone = ? WHERE id = ? AND ativo = TRUE";

        try (Connection conexao = Conexao.getConnection();
            PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, nome);
            stmt.setString(2, email);
            stmt.setString(3, telefone);
            stmt.setInt(4, id);

            int linhas = stmt.executeUpdate();
            System.out.println("Linhas atualizadas no banco: " + linhas);
            return linhas > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao atualizar usuário.", e);
        }
    }

    public boolean remover(int id) {

        String sql = "UPDATE usuarios SET ativo = FALSE WHERE id = ? AND ativo = TRUE";

        try (Connection conexao = Conexao.getConnection();
            PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, id);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao desativar usuário.", e);
        }
    }

    public List<Usuario> listarTodos() {
        
    List<Usuario> usuarios = new ArrayList<>();
    String sql = "SELECT * FROM usuarios WHERE ativo = TRUE";

    try (Connection conexao = Conexao.getConnection();
         PreparedStatement stmt = conexao.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        while (rs.next()) {
            Usuario usuario = new Usuario(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("cpf"),
                rs.getString("email"),
                rs.getString("telefone"),
                rs.getString("senha_hash"),
                true,
                rs.getBoolean("ativo")
            );

            usuarios.add(usuario);
        }

        return usuarios;

    } catch (SQLException e) {
        throw new RuntimeException("Erro ao listar usuários.", e);
    }

    }
}
