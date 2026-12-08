package com.atelie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoriaDAO {

    public List<Categoria> listar(String area) throws SQLException {
        List<Categoria> lista = new ArrayList<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "SELECT * FROM categoria WHERE area = ? ORDER BY nome")) {
            p.setString(1, area);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Categoria cat = new Categoria(r.getString("nome"), r.getString("area"));
                    cat.setId(r.getInt("id"));
                    lista.add(cat);
                }
            }
        }
        return lista;
    }

    public void inserir(Categoria cat) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO categoria (nome, area) VALUES (?, ?)")) {
            p.setString(1, cat.getNome());
            p.setString(2, cat.getArea());
            p.executeUpdate();
        }
    }

    public void renomear(int id, String novoNome) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE categoria SET nome = ? WHERE id = ?")) {
            p.setString(1, novoNome);
            p.setInt(2, id);
            p.executeUpdate();
        }
    }

    public void excluir(int id) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement("DELETE FROM categoria WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }
}