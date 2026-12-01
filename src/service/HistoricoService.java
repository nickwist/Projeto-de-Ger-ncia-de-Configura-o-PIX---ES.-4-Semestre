package service;

import database.Conexao;
import model.RegistroAtividade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class HistoricoService {

    // Registra uma nova atividade no banco de dados.
    public void registrarAtividade(int usuarioId, String tipoAtividade, String descricao) {
        String sql = """
            INSERT INTO historico_atividades
            (usuario_id, tipo_atividade, descricao, data_hora)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.setString(2, tipoAtividade);
            stmt.setString(3, descricao);
            stmt.setTimestamp(4, new Timestamp(System.currentTimeMillis()));

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao registrar atividade.", e);
        }
    }

    // Consulta o histórico de um usuário específico.
    public List<RegistroAtividade> consultarHistorico(int usuarioId) {
        List<RegistroAtividade> atividades = new ArrayList<>();

        String sql = """
            SELECT id, usuario_id, tipo_atividade, descricao, data_hora
            FROM historico_atividades
            WHERE usuario_id = ?
            ORDER BY data_hora DESC
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    atividades.add(mapearRegistro(rs));
                }
            }

            return atividades;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao consultar histórico de atividades.", e);
        }
    }

    // Consulta atividades de um usuário filtradas pelo tipo.
    public List<RegistroAtividade> consultarPorTipo(int usuarioId, String tipoAtividade) {
        List<RegistroAtividade> atividades = new ArrayList<>();

        String sql = """
            SELECT id, usuario_id, tipo_atividade, descricao, data_hora
            FROM historico_atividades
            WHERE usuario_id = ?
              AND LOWER(tipo_atividade) = LOWER(?)
            ORDER BY data_hora DESC
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.setString(2, tipoAtividade);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    atividades.add(mapearRegistro(rs));
                }
            }

            return atividades;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao consultar atividades por tipo.", e);
        }
    }

    // Lista todas as atividades registradas.
    public List<RegistroAtividade> listarTodasAtividades() {
        List<RegistroAtividade> atividades = new ArrayList<>();

        String sql = """
            SELECT id, usuario_id, tipo_atividade, descricao, data_hora
            FROM historico_atividades
            ORDER BY data_hora DESC
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                atividades.add(mapearRegistro(rs));
            }

            return atividades;

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao listar atividades.", e);
        }
    }

    // Remove o histórico de atividades de um usuário.
    public void limparHistorico(int usuarioId) {
        String sql = "DELETE FROM historico_atividades WHERE usuario_id = ?";

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao limpar histórico de atividades.", e);
        }
    }

    // Converte o resultado SQL em um objeto RegistroAtividade.
    private RegistroAtividade mapearRegistro(ResultSet rs) throws SQLException {
        Timestamp timestamp = rs.getTimestamp("data_hora");

        return new RegistroAtividade(
            rs.getInt("id"),
            rs.getInt("usuario_id"),
            rs.getString("tipo_atividade"),
            rs.getString("descricao"),
            timestamp != null ? timestamp.toLocalDateTime() : null
        );
    }
}