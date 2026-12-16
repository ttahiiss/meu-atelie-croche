package com.atelie;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProdutoDAO {

    public List<Produto> listar() throws SQLException {
        List<Produto> produtos = new ArrayList<>();
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM produto ORDER BY nome")) {
            while (r.next()) {
                Produto p = new Produto(r.getString("nome"));
                p.setId(r.getInt("id"));
                p.setTamanho(decimal(r, "tamanho"));
                p.setPeso(decimal(r, "peso"));
                p.setAgulha(decimal(r, "agulha"));
                p.setReceita(r.getString("receita"));
                p.setMinutos(inteiro(r, "minutos"));
                p.setValorHora(decimal(r, "valor_hora"));
                p.setMargem(decimal(r, "margem"));
                p.setPrecoCobrado(decimal(r, "preco_cobrado"));
                produtos.add(p);
            }
        }
        return produtos;
    }

    public List<FioUsado> listarFiosUsados(int produtoId) throws SQLException {
        String sql = "SELECT fu.id, fu.fio_id, fu.gramas, f.nome, f.preco, f.peso "
                   + "FROM fio_usado fu JOIN fio f ON f.id = fu.fio_id "
                   + "WHERE fu.produto_id = ?";
        List<FioUsado> lista = new ArrayList<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, produtoId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    double valorPorGrama = r.getDouble("preco") / r.getDouble("peso");
                    FioUsado fu = new FioUsado(r.getInt("fio_id"), r.getString("nome"),
                                               valorPorGrama, r.getDouble("gramas"));
                    fu.setId(r.getInt("id"));
                    lista.add(fu);
                }
            }
        }
        return lista;
    }

    public List<Material> listarMateriais(int produtoId) throws SQLException {
        List<Material> lista = new ArrayList<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement("SELECT * FROM material WHERE produto_id = ?")) {
            p.setInt(1, produtoId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Material m = new Material(r.getString("nome"), r.getDouble("valor"));
                    m.setId(r.getInt("id"));
                    lista.add(m);
                }
            }
        }
        return lista;
    }

    // Para cada produto, o nome do primeiro fio adicionado (o fio_usado de menor id).
    // Chave = id do produto, valor = nome do fio. Produto sem fio não aparece no mapa.
    public Map<Integer, String> primeiroFioDeCada() throws SQLException {
        String sql = "SELECT fu.produto_id, f.nome "
                   + "FROM fio_usado fu JOIN fio f ON f.id = fu.fio_id "
                   + "WHERE fu.id = (SELECT MIN(id) FROM fio_usado WHERE produto_id = fu.produto_id)";
        Map<Integer, String> mapa = new HashMap<>();
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                mapa.put(r.getInt("produto_id"), r.getString("nome"));
            }
        }
        return mapa;
    }

    public void salvar(Produto produto, List<FioUsado> fios, List<Material> materiais) throws SQLException {
        try (Connection c = Banco.conectar()) {
            c.setAutoCommit(false);
            try {
                if (produto.getId() == null) {
                    String sql = "INSERT INTO produto (nome, tamanho, peso, agulha, receita, minutos, "
                               + "valor_hora, margem, preco_cobrado) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement p = c.prepareStatement(sql)) {
                        preencher(p, produto);
                        p.executeUpdate();
                    }
                    try (Statement s = c.createStatement();
                         ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
                        produto.setId(r.getInt(1));
                    }
                } else {
                    String sql = "UPDATE produto SET nome = ?, tamanho = ?, peso = ?, agulha = ?, receita = ?, "
                               + "minutos = ?, valor_hora = ?, margem = ?, preco_cobrado = ? WHERE id = ?";
                    try (PreparedStatement p = c.prepareStatement(sql)) {
                        preencher(p, produto);
                        p.setInt(10, produto.getId());
                        p.executeUpdate();
                    }
                    apagarPartes(c, produto.getId());
                }

                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO fio_usado (produto_id, fio_id, gramas) VALUES (?, ?, ?)")) {
                    for (FioUsado fu : fios) {
                        p.setInt(1, produto.getId());
                        p.setInt(2, fu.getFioId());
                        p.setDouble(3, fu.getGramas());
                        p.executeUpdate();
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO material (produto_id, nome, valor) VALUES (?, ?, ?)")) {
                    for (Material m : materiais) {
                        p.setInt(1, produto.getId());
                        p.setString(2, m.getNome());
                        p.setDouble(3, m.getValor());
                        p.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void excluir(int id) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement("DELETE FROM produto WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    private void apagarPartes(Connection c, int produtoId) throws SQLException {
        for (String tabela : new String[]{"fio_usado", "material"}) {
            try (PreparedStatement p = c.prepareStatement(
                    "DELETE FROM " + tabela + " WHERE produto_id = ?")) {
                p.setInt(1, produtoId);
                p.executeUpdate();
            }
        }
    }

    private void preencher(PreparedStatement p, Produto produto) throws SQLException {
        p.setString(1, produto.getNome());
        p.setObject(2, produto.getTamanho());
        p.setObject(3, produto.getPeso());
        p.setObject(4, produto.getAgulha());
        p.setString(5, produto.getReceita());
        p.setObject(6, produto.getMinutos());
        p.setObject(7, produto.getValorHora());
        p.setObject(8, produto.getMargem());
        p.setObject(9, produto.getPrecoCobrado());
    }

    private Double decimal(ResultSet r, String coluna) throws SQLException {
        double valor = r.getDouble(coluna);
        return r.wasNull() ? null : valor;
    }

    private Integer inteiro(ResultSet r, String coluna) throws SQLException {
        int valor = r.getInt(coluna);
        return r.wasNull() ? null : valor;
    }
}