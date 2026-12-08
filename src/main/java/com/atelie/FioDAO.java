package com.atelie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FioDAO {

    public List<Fio> listar() throws SQLException {
        List<Fio> fios = new ArrayList<>();
        String sql = "SELECT * FROM fio ORDER BY nome";
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                Fio fio = new Fio(r.getString("nome"), r.getDouble("peso"), r.getDouble("preco"));
                fio.setId(r.getInt("id"));
                fio.setMarca(r.getString("marca"));
                int tex = r.getInt("tex");
                fio.setTex(r.wasNull() ? null : tex);
                double agulha = r.getDouble("agulha");
                fio.setAgulha(r.wasNull() ? null : agulha);
                double metragem = r.getDouble("metragem");
                fio.setMetragem(r.wasNull() ? null : metragem);
                fios.add(fio);
            }
        }
        return fios;
    }

    public void inserir(Fio fio) throws SQLException {
        String sql = "INSERT INTO fio (nome, marca, tex, agulha, peso, metragem, preco) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            preencher(p, fio);
            p.executeUpdate();
        }
    }

    public void atualizar(Fio fio) throws SQLException {
        String sql = "UPDATE fio SET nome = ?, marca = ?, tex = ?, agulha = ?, "
                   + "peso = ?, metragem = ?, preco = ? WHERE id = ?";
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            preencher(p, fio);
            p.setInt(8, fio.getId());
            p.executeUpdate();
        }
    }

    public void excluir(int id) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement("DELETE FROM fio WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    private void preencher(PreparedStatement p, Fio fio) throws SQLException {
        p.setString(1, fio.getNome());
        p.setString(2, fio.getMarca());
        p.setObject(3, fio.getTex());
        p.setObject(4, fio.getAgulha());
        p.setDouble(5, fio.getPeso());
        p.setObject(6, fio.getMetragem());
        p.setDouble(7, fio.getPreco());
    }
}