package com.atelie;

public class Categoria {

    private Integer id;
    private String nome;
    private String area;

    public Categoria(String nome, String area) {
        this.nome = nome;
        this.area = area;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getArea() { return area; }

    @Override
    public String toString() {
        return nome;
    }
}
