package com.atelie;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage janela) {
        Label texto = new Label("Olá, ateliê! 🧶");
        Scene cena = new Scene(texto, 400, 300);
        janela.setTitle("Meu Ateliê de Crochê");
        janela.setScene(cena);
        janela.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}