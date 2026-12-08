package com.atelie;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CronometroDAO {

    public List<Cronometro> listar() throws SQLException {
        List<Cronometro> lista = new ArrayList<>();
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM cronometro ORDER BY nome")) {
            while (r.next()) {
                Cronometro cr = new Cronometro(r.getString("nome"));
                cr.setId(r.getInt("id"));
                cr.setSegundosAcumulados(r.getLong("segundos_acumulados"));
                long inicio = r.getLong("iniciado_em");
                cr.setIniciadoEm(r.wasNull() ? null : inicio);
                lista.add(cr);
            }
        }
        return lista;
    }

    public void inserir(String nome) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO cronometro (nome, segundos_acumulados) VALUES (?, 0)")) {
            p.setString(1, nome);
            p.executeUpdate();
        }
    }

    public void salvarTempo(Cronometro cr) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE cronometro SET segundos_acumulados = ?, iniciado_em = ? WHERE id = ?")) {
            p.setLong(1, cr.getSegundosAcumulados());
            if (cr.getIniciadoEm() == null) {
                p.setNull(2, Types.INTEGER);
            } else {
                p.setLong(2, cr.getIniciadoEm());
            }
            p.setInt(3, cr.getId());
            p.executeUpdate();
        }
    }

    public void excluir(int id) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement("DELETE FROM cronometro WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }
}