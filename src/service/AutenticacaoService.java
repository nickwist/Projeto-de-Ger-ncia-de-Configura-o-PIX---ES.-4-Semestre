package service;

import database.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import model.RegistroLogin;
import model.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AutenticacaoService {
    private UsuarioService usuarioService;
    private Usuario usuarioLogado;

    public AutenticacaoService(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public Optional<Usuario> login(String cpfOuEmail, String senha) {
        Optional<Usuario> usuarioOpt = usuarioService.buscarPorCpfOuEmail(cpfOuEmail);

        if (usuarioOpt.isPresent() && usuarioOpt.get().verificarSenha(senha)) {
            this.usuarioLogado = usuarioOpt.get();
            registrarLogin(cpfOuEmail, true, usuarioOpt.get());
            return usuarioOpt;
        }

        registrarLogin(cpfOuEmail, false, usuarioOpt.orElse(null));
        return Optional.empty();
    }

    private void registrarLogin(String identificador, boolean sucesso, Usuario usuario) {
        String sql = "INSERT INTO historico_logins (usuario_id, id_tentado, sucesso, data_hora) VALUES (?, ?, ?, ?)";

        try (Connection conn = Conexao.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (usuario == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, usuario.getId());
            }

            stmt.setString(2, identificador);
            stmt.setBoolean(3, sucesso);
            stmt.setTimestamp(4, new Timestamp(System.currentTimeMillis()));

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao registrar tentativa de login.", e);
        }
    }

    public void logout() {
        this.usuarioLogado = null;
    }

    public boolean estaAutenticado() {
        return this.usuarioLogado != null;
    }

    public Optional<Usuario> getUsuarioLogado() {
        return Optional.ofNullable(this.usuarioLogado);
    }

    public List<RegistroLogin> getHistoricoLogins() {
        List<RegistroLogin> historico = new ArrayList<>();
    
        String sql = "SELECT id_tentado, sucesso, data_hora FROM historico_logins ORDER BY data_hora DESC";

        try (Connection conn = Conexao.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            java.sql.ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                RegistroLogin registro = new RegistroLogin(
                    rs.getString("id_tentado"),
                    rs.getBoolean("sucesso")
                );

                historico.add(registro);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao consultar histórico de logins.", e);
        }

        return historico;
        }
}