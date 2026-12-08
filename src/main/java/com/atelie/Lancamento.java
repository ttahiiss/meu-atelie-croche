package com.atelie;

public class Lancamento {

    private Integer id;
    private String mes;
    private String data;
    private String nome;
    private String tipo;
    private double valor;
    private String area;
    private Integer categoriaId;
    private String categoriaNome;
    private Integer parcelamentoId;
    private Integer numeroParcela;
    private Integer totalParcelas;

    public Lancamento(String mes, String nome, String tipo, double valor, String area) {
        this.mes = mes;
        this.nome = nome;
        this.tipo = tipo;
        this.valor = valor;
        this.area = area;
    }

    public String getNomeExibicao() {
        if (numeroParcela == null || totalParcelas == null) {
            return nome;
        }
        return nome + " (" + numeroParcela + "/" + totalParcelas + ")";
    }

    public boolean isEntrada() {
        return "entrada".equals(tipo);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getMes() { return mes; }
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }
    public String getNome() { return nome; }
    public String getTipo() { return tipo; }
    public double getValor() { return valor; }
    public String getArea() { return area; }
    public Integer getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Integer categoriaId) { this.categoriaId = categoriaId; }
    public String getCategoriaNome() { return categoriaNome; }
    public void setCategoriaNome(String categoriaNome) { this.categoriaNome = categoriaNome; }
    public Integer getParcelamentoId() { return parcelamentoId; }
    public void setParcelamentoId(Integer parcelamentoId) { this.parcelamentoId = parcelamentoId; }
    public Integer getNumeroParcela() { return numeroParcela; }
    public void setNumeroParcela(Integer numeroParcela) { this.numeroParcela = numeroParcela; }
    public Integer getTotalParcelas() { return totalParcelas; }
    public void setTotalParcelas(Integer totalParcelas) { this.totalParcelas = totalParcelas; }
}