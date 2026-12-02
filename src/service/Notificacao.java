package service;

import database.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import model.StatusTransacao;
import model.Transacao;
import model.Usuario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Notificacao {

    public void notificarUsuario(Transacao transacao, Usuario usuario) {
        if (transacao==null || usuario == null){
            throw new IllegalArgumentException(
                "Transação e usuário não podem ser nulos.");
        }

        String mensagem;

        // Verifica se o usuário é o remetente ou destinatário da transação
        if (transacao.getContaOrigem().getDono().getId() == usuario.getId()) {
            mensagem = String.format(
                "PIX ENVIADO: Olá %s! Você enviou R$ %.2f. Status: %s. ID: %d.",
                usuario.getNome(),
                transacao.getValor(),
                transacao.getStatus(),
                transacao.getId()
            );
        } else if (transacao.getContaDestino().getDono().getId() == usuario.getId()) {
            mensagem = String.format(
                "PIX RECEBIDO: Olá %s! Você recebeu R$ %.2f. Status: %s. ID: %d.",
                usuario.getNome(),
                transacao.getValor(),
                transacao.getStatus(),
                transacao.getId()
            );
        } else {
            return; // O usuário não está envolvido na transação
        }

        salvarNotificacao(usuario.getId(), mensagem);

        System.out.println(mensagem); // Para fins de depuração, imprime a notificação no console
    }

    public void notificarEstorno(Transacao transacao) {
        if (transacao==null){
            throw new IllegalArgumentException(
                "A transação não pode ser nula."
            );
        }

        if (transacao.getStatus() != StatusTransacao.ESTORNADA) {
            throw new IllegalArgumentException(
                "Não é possível notificar um estorno não realizado."
            );
        }

        Usuario origem = transacao.getContaOrigem().getDono();
        Usuario destino = transacao.getContaDestino().getDono();

        String mensagemOrigem = String.format(
            "PIX ESTORNADO: Olá %s! O PIX enviado de R$ %.2f foi estornado. ID: %d.",
            origem.getNome(),
            transacao.getValor(),
            transacao.getId()
        );

        String mensagemDestino = String.format(
            "PIX ESTORNADO: Olá %s! O PIX recebido de R$ %.2f foi estornado. ID: %d.",
            destino.getNome(),
            transacao.getValor(),
            transacao.getId()
        );

        salvarNotificacao(origem.getId(), mensagemOrigem);
        salvarNotificacao(destino.getId(), mensagemDestino);

        System.out.println(mensagemOrigem); // Para fins de depuração, imprime a notificação no console
        System.out.println(mensagemDestino); // Para fins de depuração, imprime a notificação no console

    }

    public List<String> listarNotificacoes(Usuario usuario) {
        List<String> notificacoes = new ArrayList<>();
       
        if (usuario == null) {
            return notificacoes; // Retorna lista vazia se o usuário for nulo
        }

        String sql = """
            SELECT mensagem FROM notificacoes
            WHERE usuario_id = ?
            ORDER BY data_hora DESC
        """;

        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuario.getId());
            try (java.sql.ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notificacoes.add(rs.getString("mensagem"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao listar notificações", e);
        }

        return notificacoes;
        
    /*Recebe o usuário cujo histórico queremos consultar.
    Verifica se o usuário é nulo.
    Procura as notificações pelo ID do usuário.
    Se não existir histórico, retorna uma lista vazia.*/

    }

    private void salvarNotificacao(int usuarioId, String mensagem) {
        String sql = "INSERT INTO notificacoes (usuario_id, mensagem, data_hora, lida) VALUES (?, ?, ?, ?)";

        try (Connection conn = Conexao.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            stmt.setString(2, mensagem);
            stmt.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
            stmt.setBoolean(4, false);

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao salvar notificação.", e);
        }
    }
}
