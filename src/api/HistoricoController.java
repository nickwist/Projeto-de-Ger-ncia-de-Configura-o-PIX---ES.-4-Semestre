package api;

import io.javalin.Javalin;
import io.javalin.http.Context;
import java.util.List;
import model.RegistroAtividade;
import service.HistoricoService;
import service.TokenService;

public class HistoricoController {

    private final HistoricoService historico;
    private final TokenService tokens;

    public HistoricoController(
            HistoricoService historico,
            TokenService tokens) {
        this.historico = historico;
        this.tokens = tokens;
    }

    public void registrar(Javalin app) {
        app.get("/historico", this::consultar);
    }

    private void consultar(Context ctx) {
        String authorization = ctx.header("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            throw new ApiException(
                    401,
                    "TOKEN_AUSENTE",
                    "Informe o token no cabecalho Authorization."
            );
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()) {
            throw new ApiException(
                    401,
                    "TOKEN_INVALIDO",
                    "O token informado e invalido."
            );
        }

        int usuarioId = tokens.buscarUsuarioId(token)
                .orElseThrow(() -> new ApiException(
                        401,
                        "TOKEN_INVALIDO",
                        "O token informado e invalido ou expirou."
                ));

        String tipo = ctx.queryParam("tipo");

        List<RegistroAtividade> registros;

        if (tipo == null || tipo.isBlank()) {
            registros = historico.consultarHistorico(usuarioId);
        } else {
            registros = historico.consultarPorTipo(
                    usuarioId,
                    tipo.trim()
            );
        }

        ctx.json(
                registros.stream()
                        .map(HistoricoResposta::de)
                        .toList()
        );
    }

    public record HistoricoResposta(
            int id,
            int usuarioId,
            String tipoAtividade,
            String descricao,
            String dataHora) {

        static HistoricoResposta de(RegistroAtividade registro) {
            return new HistoricoResposta(
                    registro.getId(),
                    registro.getUsuarioId(),
                    registro.getTipoAtividade(),
                    registro.getDescricao(),
                    registro.getDataHora() == null
                            ? null
                            : registro.getDataHora().toString()
            );
        }
    }
}