package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RegistroAtividade {

    private int id;
    private int usuarioId;
    private String tipoAtividade;
    private String descricao;
    private LocalDateTime dataHora;

    public RegistroAtividade(int usuarioId, String tipoAtividade, String descricao) {
        this.usuarioId = usuarioId;
        this.tipoAtividade = tipoAtividade;
        this.descricao = descricao;
        this.dataHora = LocalDateTime.now();
    }

    public RegistroAtividade(int id, int usuarioId, String tipoAtividade,
            String descricao, LocalDateTime dataHora) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.tipoAtividade = tipoAtividade;
        this.descricao = descricao;
        this.dataHora = dataHora;
    }

    public int getId() {
        return id;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public String getTipoAtividade() {
        return tipoAtividade;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    @Override
    public String toString() {
        String dataFormatada = dataHora.format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
        );

        return "[" + dataFormatada + "] "
                + tipoAtividade + " - " + descricao;
    }
}