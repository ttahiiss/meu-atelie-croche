package com.atelie;

import java.time.Instant;

public class Cronometro {

    private Integer id;
    private String nome;
    private long segundosAcumulados;
    private Long iniciadoEm;

    public Cronometro(String nome) {
        this.nome = nome;
    }

    public boolean isRodando() {
        return iniciadoEm != null;
    }

    public long segundosTotais() {
        long total = segundosAcumulados;
        if (iniciadoEm != null) {
            total += Instant.now().getEpochSecond() - iniciadoEm;
        }
        return total;
    }

    public String textoTempo() {
        long s = segundosTotais();
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    @Override
    public String toString() {
        return (isRodando() ? "⏱ " : "⏸ ") + nome + "   " + textoTempo();
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNome() { return nome; }
    public long getSegundosAcumulados() { return segundosAcumulados; }
    public void setSegundosAcumulados(long s) { this.segundosAcumulados = s; }
    public Long getIniciadoEm() { return iniciadoEm; }
    public void setIniciadoEm(Long iniciadoEm) { this.iniciadoEm = iniciadoEm; }
}