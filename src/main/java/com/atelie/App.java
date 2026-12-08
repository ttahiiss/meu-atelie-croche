package com.atelie;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage janela) {
        Scene cena = new Scene(new FioTela().criar(), 900, 450);
        janela.setTitle("Meu Ateliê de Crochê - Fios");
        janela.setScene(cena);
        janela.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}