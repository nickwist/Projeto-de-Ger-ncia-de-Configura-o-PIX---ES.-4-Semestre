package api;

import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.Map;
import model.Usuario;
import service.AutenticacaoService;
import service.TokenService;

public class AuthController {

    public record LoginRequest(String cpfOuEmail, String senha) {
    }

    public record LoginResposta(
            String mensagem,
            String token,
            int usuarioId,
            String nome
    ) {
    }

    private final AutenticacaoService autenticacao;
    private final TokenService tokens;

    public AuthController(
            AutenticacaoService autenticacao,
            TokenService tokens
    ) {
        this.autenticacao = autenticacao;
        this.tokens = tokens;
    }

    public void registrar(Javalin app) {
        app.post("/login", this::login);
        app.post("/logout", this::logout);
    }

    private void login(Context ctx) {
        LoginRequest req = ctx.bodyAsClass(LoginRequest.class);

        if (req == null) {
            throw ApiException.invalido(
                    "CORPO_AUSENTE",
                    "O corpo da requisição é obrigatório."
            );
        }

        String identificador = Validacao.textoObrigatorio(
                req.cpfOuEmail(),
                "cpfOuEmail"
        );

        if (req.senha() == null || req.senha().isBlank()) {
            throw ApiException.invalido(
                    "SENHA_OBRIGATORIA",
                    "O campo 'senha' é obrigatório."
            );
        }

        Usuario usuario = autenticacao
                .autenticar(identificador, req.senha())
                .orElseThrow(() -> new ApiException(
                        401,
                        "CREDENCIAIS_INVALIDAS",
                        "CPF/e-mail ou senha incorretos."
                ));

        String token = tokens.gerarToken(usuario.getId());

        Logs.evento(Logs.cid(ctx), "login_realizado", Map.of(
                "usuarioId", usuario.getId()
        ));

        ctx.json(new LoginResposta(
                "Login realizado com sucesso.",
                token,
                usuario.getId(),
                usuario.getNome()
        ));
    }

    private void logout(Context ctx) {
        String authorization = ctx.header("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            throw new ApiException(
                    401,
                    "TOKEN_AUSENTE",
                    "Informe o token no cabeçalho Authorization."
            );
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()) {
            throw new ApiException(
                    401,
                    "TOKEN_INVALIDO",
                    "O token informado é inválido."
            );
        }

        Integer usuarioId = tokens.buscarUsuarioId(token)
                .orElseThrow(() -> new ApiException(
                        401,
                        "TOKEN_INVALIDO",
                        "O token informado é inválido ou expirou."
                ));

        autenticacao.registrarLogout(usuarioId);
        tokens.invalidarToken(token);

        Logs.evento(Logs.cid(ctx), "logout_realizado", Map.of(
                "usuarioId", usuarioId
        ));

        ctx.json(Map.of(
                "mensagem", "Logout realizado com sucesso."
        ));
    }
}