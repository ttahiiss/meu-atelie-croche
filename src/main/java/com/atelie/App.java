package com.atelie;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class App extends Application {

        @Override
    public void start(Stage janela) {
        TabPane abas = new TabPane();
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        abas.getTabs().add(new Tab("Fios", new FioTela().criar()));
        abas.getTabs().add(new Tab("Produtos", new ProdutoTela().criar()));
        abas.getTabs().add(new Tab("Financeiro"));

        Scene cena = new Scene(abas, 1100, 700);
        janela.setTitle("Meu Ateliê de Crochê");
        janela.setScene(cena);
        janela.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}