package com.atelie;

import java.sql.*;

public class ConfiguracaoDAO {

    public double valorHora() throws SQLException {
        return ler("valor_hora");
    }

    public double margem() throws SQLException {
        return ler("margem");
    }
    
        public void salvar(double valorHora, double margem) throws SQLException {
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE configuracao SET valor_hora = ?, margem = ?")) {
            p.setDouble(1, valorHora);
            p.setDouble(2, margem);
            p.executeUpdate();
        }
    }

    private double ler(String coluna) throws SQLException {
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT " + coluna + " FROM configuracao LIMIT 1")) {
            return r.next() ? r.getDouble(1) : 0;
        }
    }
}