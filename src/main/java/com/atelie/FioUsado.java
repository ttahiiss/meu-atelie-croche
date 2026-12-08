package com.atelie;

public class FioUsado {

    private Integer id;
    private int fioId;
    private String nomeFio;
    private double valorPorGrama;
    private double gramas;

    public FioUsado(int fioId, String nomeFio, double valorPorGrama, double gramas) {
        this.fioId = fioId;
        this.nomeFio = nomeFio;
        this.valorPorGrama = valorPorGrama;
        this.gramas = gramas;
    }

    public double custo() {
        return gramas * valorPorGrama;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public int getFioId() { return fioId; }
    public String getNomeFio() { return nomeFio; }
    public double getValorPorGrama() { return valorPorGrama; }
    public double getGramas() { return gramas; }
}