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

    private final UsuarioService usuarioService;
    private final HistoricoService historicoService;
    private Usuario usuarioLogado;

    public AutenticacaoService(UsuarioService usuarioService) {
        this(usuarioService, new HistoricoService());
    }

    public AutenticacaoService(
            UsuarioService usuarioService,
            HistoricoService historicoService) {
        this.usuarioService = usuarioService;
        this.historicoService = historicoService;
    }

    // Login utilizado pelo sistema de terminal.
    public Optional<Usuario> login(String cpfOuEmail, String senha) {
        Optional<Usuario> usuarioOpt = autenticar(cpfOuEmail, senha);

        if (usuarioOpt.isPresent()) {
            this.usuarioLogado = usuarioOpt.get();
        }

        return usuarioOpt;
    }

    // Autenticação utilizada pela API.
    // Não modifica o usuário logado no terminal.
    public Optional<Usuario> autenticar(
            String cpfOuEmail, String senha) {

        Optional<Usuario> usuarioOpt =
                usuarioService.buscarPorCpfOuEmail(cpfOuEmail);

        if (usuarioOpt.isPresent()
                && usuarioOpt.get().verificarSenha(senha)) {

            registrarLogin(cpfOuEmail, true, usuarioOpt.get());

            historicoService.registrarAtividade(
                    usuarioOpt.get().getId(),
                    "LOGIN",
                    "Login realizado com sucesso."
            );

            return usuarioOpt;
        }

        registrarLogin(cpfOuEmail, false, usuarioOpt.orElse(null));

        return Optional.empty();
    }

    // Registra tentativas de login no PostgreSQL.
    private void registrarLogin(
            String identificador,
            boolean sucesso,
            Usuario usuario) {

        String sql = """
            INSERT INTO historico_logins
            (usuario_id, id_tentado, sucesso, data_hora)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            if (usuario == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, usuario.getId());
            }

            stmt.setString(2, identificador);
            stmt.setBoolean(3, sucesso);
            stmt.setTimestamp(
                    4, new Timestamp(System.currentTimeMillis()));

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao registrar tentativa de login.", e);
        }
    }

    // Logout do sistema de terminal.
    public void logout() {
        if (usuarioLogado != null) {
            registrarLogout(usuarioLogado.getId());
        }

        usuarioLogado = null;
    }

    // Registro de logout utilizado também pela API.
    public void registrarLogout(int usuarioId) {
        historicoService.registrarAtividade(
                usuarioId,
                "LOGOUT",
                "Logout realizado com sucesso."
        );
    }

    public boolean estaAutenticado() {
        return usuarioLogado != null;
    }

    public Optional<Usuario> getUsuarioLogado() {
        return Optional.ofNullable(usuarioLogado);
    }

    // Consulta o histórico de tentativas de login.
    public List<RegistroLogin> getHistoricoLogins() {
        List<RegistroLogin> historico = new ArrayList<>();

        String sql = """
            SELECT id_tentado, sucesso
            FROM historico_logins
            ORDER BY data_hora DESC
            """;

        try (Connection conexao = Conexao.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                historico.add(new RegistroLogin(
                        rs.getString("id_tentado"),
                        rs.getBoolean("sucesso")
                ));
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao consultar histórico de logins.", e);
        }

        return historico;
    }
}