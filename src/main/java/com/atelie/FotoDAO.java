package com.atelie;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FotoDAO {

    // fotos de um produto, a capa primeiro e depois na ordem em que foram adicionadas
    public List<Foto> listar(int produtoId) throws SQLException {
        List<Foto> fotos = new ArrayList<>();
        try (Connection c = Banco.conectar();
             PreparedStatement p = c.prepareStatement(
                     "SELECT * FROM foto WHERE produto_id = ? ORDER BY eh_capa DESC, id")) {
            p.setInt(1, produtoId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Foto f = new Foto(r.getInt("produto_id"), r.getString("caminho"));
                    f.setId(r.getInt("id"));
                    f.setCapa(r.getInt("eh_capa") == 1);
                    fotos.add(f);
                }
            }
        }
        return fotos;
    }

    // Para cada produto, o caminho da capa. Se nenhuma foto estiver marcada como capa,
    // usa a primeira adicionada. Produto sem foto não aparece no mapa.
    public Map<Integer, String> capaDeCada() throws SQLException {
        String sql = "SELECT f.produto_id, f.caminho FROM foto f "
                   + "WHERE f.id = (SELECT id FROM foto WHERE produto_id = f.produto_id "
                   + "              ORDER BY eh_capa DESC, id LIMIT 1)";
        Map<Integer, String> mapa = new HashMap<>();
        try (Connection c = Banco.conectar();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                mapa.put(r.getInt("produto_id"), r.getString("caminho"));
            }
        }
        return mapa;
    }

    // a primeira foto de um produto já entra como capa
    public void inserir(Foto foto) throws SQLException {
        try (Connection c = Banco.conectar()) {
            boolean jaTemFoto;
            try (PreparedStatement p = c.prepareStatement("SELECT COUNT(*) FROM foto WHERE produto_id = ?")) {
                p.setInt(1, foto.getProdutoId());
                try (ResultSet r = p.executeQuery()) {
                    jaTemFoto = r.getInt(1) > 0;
                }
            }
            foto.setCapa(!jaTemFoto);
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO foto (produto_id, caminho, eh_capa) VALUES (?, ?, ?)")) {
                p.setInt(1, foto.getProdutoId());
                p.setString(2, foto.getCaminho());
                p.setInt(3, foto.isCapa() ? 1 : 0);
                p.executeUpdate();
            }
            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
                foto.setId(r.getInt(1));
            }
        }
    }

    // tira a capa de todas as fotos do produto e põe só nesta (as duas coisas juntas ou nenhuma)
    public void definirCapa(Foto foto) throws SQLException {
        try (Connection c = Banco.conectar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement("UPDATE foto SET eh_capa = 0 WHERE produto_id = ?")) {
                    p.setInt(1, foto.getProdutoId());
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("UPDATE foto SET eh_capa = 1 WHERE id = ?")) {
                    p.setInt(1, foto.getId());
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
             PreparedStatement p = c.prepareStatement("DELETE FROM foto WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }
}
