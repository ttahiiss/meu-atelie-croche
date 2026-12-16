package com.atelie;

public class Foto {

    private Integer id;
    private int produtoId;
    private String caminho;   // relativo à raiz do projeto, ex.: fotos/3_1734000000000.jpg
    private boolean capa;

    public Foto(int produtoId, String caminho) {
        this.produtoId = produtoId;
        this.caminho = caminho;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public int getProdutoId() { return produtoId; }

    public String getCaminho() { return caminho; }

    public boolean isCapa() { return capa; }
    public void setCapa(boolean capa) { this.capa = capa; }
}
