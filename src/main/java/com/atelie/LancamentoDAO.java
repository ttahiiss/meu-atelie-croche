package com.atelie;

import java.sql.*;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class LancamentoDAO {

    public List<Lancamento> listar(String mes, String area) throws SQLException {
        String sql = "SELECT l.*, c.nome AS categoria_nome, p.total_parcelas "
                   + "FROM lancamento l "
                   + "LEFT JOIN categoria c ON c.id = l.categoria_id "
                   + "LEFT JOIN parcelamento p ON p.id = l.parcelamento_id "
                   + "WHERE l.mes = ? AND l.area = ? "
                   + "ORDER BY l.data, l.id";
        List<Lancamento> lista = new ArrayList<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, mes);
            p.setString(2, area);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Lancamento l = new Lancamento(r.getString("mes"), r.getString("nome"),
                            r.getString("tipo"), r.getDouble("valor"), r.getString("area"));
                    l.setId(r.getInt("id"));
                    l.setData(r.getString("data"));
                    l.setCategoriaId(inteiro(r, "categoria_id"));
                    l.setCategoriaNome(r.getString("categoria_nome"));
                    l.setParcelamentoId(inteiro(r, "parcelamento_id"));
                    l.setNumeroParcela(inteiro(r, "numero_parcela"));
                    l.setTotalParcelas(inteiro(r, "total_parcelas"));
                    lista.add(l);
                }
            }
        }
        return lista;
    }

    public void inserir(Lancamento l) throws SQLException {
        try (Connection c = Banco.conectar()) {
            inserir(c, l);
        }
    }

    public void inserirParcelado(Lancamento primeira, int totalParcelas) throws SQLException {
        try (Connection c = Banco.conectar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO parcelamento (nome, valor_parcela, total_parcelas) VALUES (?, ?, ?)")) {
                    p.setString(1, primeira.getNome());
                    p.setDouble(2, primeira.getValor());
                    p.setInt(3, totalParcelas);
                    p.executeUpdate();
                }
                int parcelamentoId;
                try (Statement s = c.createStatement();
                     ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
                    parcelamentoId = r.getInt(1);
                }

                YearMonth mesInicial = YearMonth.parse(primeira.getMes());
                for (int i = 1; i <= totalParcelas; i++) {
                    String mes = mesInicial.plusMonths(i - 1).toString();
                    Lancamento parcela = new Lancamento(mes, primeira.getNome(), primeira.getTipo(),
                            primeira.getValor(), primeira.getArea());
                    parcela.setCategoriaId(primeira.getCategoriaId());
                    parcela.setParcelamentoId(parcelamentoId);
                    parcela.setNumeroParcela(i);
                    if (i == 1) {
                        parcela.setData(primeira.getData());
                    }
                    inserir(c, parcela);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // muda um lançamento só (o mês e a parcela continuam os mesmos)
    public void atualizar(Lancamento l) throws SQLException {
        String sql = "UPDATE lancamento SET data = ?, nome = ?, tipo = ?, valor = ?, categoria_id = ? "
                   + "WHERE id = ?";
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, l.getData());
            p.setString(2, l.getNome());
            p.setString(3, l.getTipo());
            p.setDouble(4, l.getValor());
            p.setObject(5, l.getCategoriaId());
            p.setInt(6, l.getId());
            p.executeUpdate();
        }
    }

    // Muda nome, tipo, valor e categoria de TODAS as parcelas da compra (e o registro do parcelamento).
    // A data só muda na parcela que foi editada; cada parcela continua no seu mês.
    public void atualizarParcelamento(Lancamento l) throws SQLException {
        try (Connection c = Banco.conectar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE lancamento SET nome = ?, tipo = ?, valor = ?, categoria_id = ? "
                        + "WHERE parcelamento_id = ?")) {
                    p.setString(1, l.getNome());
                    p.setString(2, l.getTipo());
                    p.setDouble(3, l.getValor());
                    p.setObject(4, l.getCategoriaId());
                    p.setInt(5, l.getParcelamentoId());
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE lancamento SET data = ? WHERE id = ?")) {
                    p.setString(1, l.getData());
                    p.setInt(2, l.getId());
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE parcelamento SET nome = ?, valor_parcela = ? WHERE id = ?")) {
                    p.setString(1, l.getNome());
                    p.setDouble(2, l.getValor());
                    p.setInt(3, l.getParcelamentoId());
                    p.executeUpdate();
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
             PreparedStatement p = c.prepareStatement("DELETE FROM lancamento WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    public void excluirParcelamento(int parcelamentoId) throws SQLException {
        try (Connection c = Banco.conectar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "DELETE FROM lancamento WHERE parcelamento_id = ?")) {
                    p.setInt(1, parcelamentoId);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "DELETE FROM parcelamento WHERE id = ?")) {
                    p.setInt(1, parcelamentoId);
                    p.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

        public double saldo(String mes, String area) throws SQLException {
        String sql = "SELECT COALESCE(SUM(CASE WHEN tipo = 'entrada' THEN valor ELSE -valor END), 0) "
                   + "FROM lancamento WHERE mes = ? AND area = ?";
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, mes);
            p.setString(2, area);
            try (ResultSet r = p.executeQuery()) {
                return r.getDouble(1);
            }
        }
    }

    // Soma de entradas e saídas desde o primeiro lançamento até o mês dado (inclusive).
    // Devolve {entradas, saidas}. "2026-03" <= "2026-12" funciona porque o mês é texto ano-mês.
    public double[] totaisAte(String mes, String area) throws SQLException {
        String sql = "SELECT "
                   + "COALESCE(SUM(CASE WHEN tipo = 'entrada' THEN valor ELSE 0 END), 0), "
                   + "COALESCE(SUM(CASE WHEN tipo = 'saida' THEN valor ELSE 0 END), 0) "
                   + "FROM lancamento WHERE area = ? AND mes <= ?";
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, area);
            p.setString(2, mes);
            try (ResultSet r = p.executeQuery()) {
                return new double[]{r.getDouble(1), r.getDouble(2)};
            }
        }
    }

        public Map<String, double[]> totaisPorMes(int ano, String area) throws SQLException {
        String sql = "SELECT mes, "
                   + "SUM(CASE WHEN tipo = 'entrada' THEN valor ELSE 0 END) AS entradas, "
                   + "SUM(CASE WHEN tipo = 'saida' THEN valor ELSE 0 END) AS saidas "
                   + "FROM lancamento WHERE area = ? AND mes LIKE ? "
                   + "GROUP BY mes";
        Map<String, double[]> totais = new HashMap<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, area);
            p.setString(2, ano + "-%");
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    totais.put(r.getString("mes"),
                            new double[]{r.getDouble("entradas"), r.getDouble("saidas")});
                }
            }
        }
        return totais;
    }

    private void inserir(Connection c, Lancamento l) throws SQLException {
        String sql = "INSERT INTO lancamento (mes, data, nome, tipo, valor, area, categoria_id, "
                   + "parcelamento_id, numero_parcela) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, l.getMes());
            p.setString(2, l.getData());
            p.setString(3, l.getNome());
            p.setString(4, l.getTipo());
            p.setDouble(5, l.getValor());
            p.setString(6, l.getArea());
            p.setObject(7, l.getCategoriaId());
            p.setObject(8, l.getParcelamentoId());
            p.setObject(9, l.getNumeroParcela());
            p.executeUpdate();
        }
    }

    private Integer inteiro(ResultSet r, String coluna) throws SQLException {
        int valor = r.getInt(coluna);
        return r.wasNull() ? null : valor;
    }
}