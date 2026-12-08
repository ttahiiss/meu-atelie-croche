package com.atelie;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class App extends Application {

        @Override
    public void start(Stage janela) {
        String mensagem;
        String sql = "SELECT COUNT(*) FROM sqlite_master "
                   + "WHERE type = 'table' AND name NOT LIKE 'sqlite_%'";

        try (Connection conexao = Banco.conectar();
             Statement comando = conexao.createStatement();
             ResultSet resultado = comando.executeQuery(sql)) {

            int tabelas = resultado.getInt(1);
            mensagem = "Banco conectado! " + tabelas + " tabelas 🧶";

        } catch (SQLException erro) {
            mensagem = "Erro no banco: " + erro.getMessage();
        }

        Label texto = new Label(mensagem);
        Scene cena = new Scene(texto, 400, 300);
        janela.setTitle("Meu Ateliê de Crochê");
        janela.setScene(cena);
        janela.show();
    }
}