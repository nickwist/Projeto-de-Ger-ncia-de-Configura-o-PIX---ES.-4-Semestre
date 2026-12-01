package service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TokenService {

    private final Map<String, Integer> tokens = new ConcurrentHashMap<>();

    // Gera um token e associa ao ID do usuário.
    public String gerarToken(int usuarioId) {
        String token = UUID.randomUUID().toString();

        tokens.put(token, usuarioId);

        return token;
    }

    // Identifica o usuário associado ao token.
    public Optional<Integer> buscarUsuarioId(String token) {
        return Optional.ofNullable(tokens.get(token));
    }

    // Verifica se o token é válido.
    public boolean tokenValido(String token) {
        return token != null && tokens.containsKey(token);
    }

    // Invalida o token durante o logout.
    public void invalidarToken(String token) {
        if (token != null) {
            tokens.remove(token);
        }
    }
}