package service;

import database.Conexao;
import model.Contato;
import model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ContatoService {

    private final UsuarioService usuarios = new UsuarioService();

    public boolean adicionarContato(Usuario dono, Usuario usuarioContato) {

        if (dono == null || usuarioContato == null) {
            return false; // Não é possível adicionar um contato nulo
        }

        if (dono.getId() == usuarioContato.getId()) {
            return false; // Não é possível adicionar a si mesmo como contato
        }

        String consulta = """
            SELECT 1 FROM contatos
            WHERE usuario_id = ? AND contato_id= ?
        """;

        String insercao = """
            INSERT INTO contatos (usuario_id, contato_id)
            VALUES (?, ?)
        """;

        try (Connection conn = Conexao.getConnection()) {
            try(PreparedStatement stmt = conn.prepareStatement(consulta)) {
                stmt.setInt(1, dono.getId());
                stmt.setInt(2, usuarioContato.getId());

                try(ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try(PreparedStatement stmt = conn.prepareStatement(insercao)) {
                stmt.setInt(1, dono.getId());
                stmt.setInt(2, usuarioContato.getId());

                return stmt.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao adicionar contato", e);
        } 
    }
 

    public List<Contato> listarContatos(Usuario dono) {

        List<Contato> lista = new ArrayList<>();

        if (dono == null) {
            return lista; // Retorna lista vazia se o dono for nulo
        }

        String sql = """
            SELECT contato_id FROM contatos
            WHERE usuario_id = ?
            ORDER BY contato_id
        """;

        try (Connection conn = Conexao.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, dono.getId());
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        int idContato = rs.getInt("contato_id");
                        
                        usuarios.buscarPorId(idContato).ifPresent(usuario -> lista.add(new Contato(usuario)));
                    }
                }
                return lista;
        }  
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao listar contatos", e);
            }
        
    }

    public boolean removerContato(Usuario dono, int idContato) {

        if (dono == null) {
            return false; // Não é possível remover contato de um dono nulo
        }

        String sql = """
            DELETE FROM contatos 
            WHERE usuario_id = ? AND contato_id = ?
        """;
        
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, dono.getId());
            stmt.setInt(2, idContato);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao remover contato.", e);
        }
    }
}
   