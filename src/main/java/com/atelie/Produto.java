package com.atelie;

public class Produto {

    private Integer id;
    private String nome;
    private Double tamanho;
    private Double peso;
    private Double agulha;
    private String receita;
    private Integer minutos;
    private Double valorHora;
    private Double margem;
    private Double precoCobrado;

    public Produto(String nome) {
        this.nome = nome;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public Double getTamanho() { return tamanho; }
    public void setTamanho(Double tamanho) { this.tamanho = tamanho; }

    public Double getPeso() { return peso; }
    public void setPeso(Double peso) { this.peso = peso; }

    public Double getAgulha() { return agulha; }
    public void setAgulha(Double agulha) { this.agulha = agulha; }

    public String getReceita() { return receita; }
    public void setReceita(String receita) { this.receita = receita; }

    public Integer getMinutos() { return minutos; }
    public void setMinutos(Integer minutos) { this.minutos = minutos; }

    public Double getValorHora() { return valorHora; }
    public void setValorHora(Double valorHora) { this.valorHora = valorHora; }

    public Double getMargem() { return margem; }
    public void setMargem(Double margem) { this.margem = margem; }

    public Double getPrecoCobrado() { return precoCobrado; }
    public void setPrecoCobrado(Double precoCobrado) { this.precoCobrado = precoCobrado; }
}