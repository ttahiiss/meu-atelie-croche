package com.atelie;

public class Fio {

    private Integer id;
    private String nome;
    private String marca;
    private Integer tex;
    private Double agulha;
    private double peso;
    private Double metragem;
    private double preco;

    public Fio(String nome, double peso, double preco) {
        this.nome = nome;
        this.peso = peso;
        this.preco = preco;
    }

    public double valorPorGrama() {
        return preco / peso;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public Integer getTex() { return tex; }
    public void setTex(Integer tex) { this.tex = tex; }

    public Double getAgulha() { return agulha; }
    public void setAgulha(Double agulha) { this.agulha = agulha; }

    public double getPeso() { return peso; }
    public void setPeso(double peso) { this.peso = peso; }

    public Double getMetragem() { return metragem; }
    public void setMetragem(Double metragem) { this.metragem = metragem; }

    public double getPreco() { return preco; }
    public void setPreco(double preco) { this.preco = preco; }
}