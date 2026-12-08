package com.atelie;

import java.sql.SQLException;
import java.time.Instant;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

public class CronometroTela {

    private interface AcaoBanco {
        void rodar() throws SQLException;
    }

    private final CronometroDAO dao = new CronometroDAO();
    private final ListView<Cronometro> lista = new ListView<>();

    public Parent criar() {
        TextField campoNome = new TextField();
        campoNome.setPromptText("Nome (ex.: Ursinho azul)");
        Button novo = new Button("Novo");
        Button iniciarPausar = new Button("Iniciar / Pausar");
        Button zerar = new Button("Zerar");
        Button excluir = new Button("Excluir");

        novo.setOnAction(e -> {
            String nome = campoNome.getText().trim();
            if (nome.isEmpty()) return;
            executar(() -> dao.inserir(nome));
            campoNome.clear();
        });

        iniciarPausar.setOnAction(e -> {
            Cronometro c = lista.getSelectionModel().getSelectedItem();
            if (c == null) return;
            if (c.isRodando()) {
                c.setSegundosAcumulados(c.segundosTotais());
                c.setIniciadoEm(null);
            } else {
                c.setIniciadoEm(Instant.now().getEpochSecond());
            }
            executar(() -> dao.salvarTempo(c));
        });

        zerar.setOnAction(e -> {
            Cronometro c = lista.getSelectionModel().getSelectedItem();
            if (c == null) return;
            c.setSegundosAcumulados(0);
            c.setIniciadoEm(null);
            executar(() -> dao.salvarTempo(c));
        });

        excluir.setOnAction(e -> {
            Cronometro c = lista.getSelectionModel().getSelectedItem();
            if (c == null) return;
            Alert pergunta = new Alert(Alert.AlertType.CONFIRMATION, "Excluir \"" + c.getNome() + "\"?");
            if (pergunta.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                executar(() -> dao.excluir(c.getId()));
            }
        });

        lista.setStyle("-fx-font-size: 18px;");
        Timeline relogio = new Timeline(new KeyFrame(Duration.seconds(1), e -> lista.refresh()));
        relogio.setCycleCount(Animation.INDEFINITE);
        relogio.play();

        carregar();

        VBox tela = new VBox(10,
                new HBox(8, campoNome, novo),
                lista,
                new HBox(8, iniciarPausar, zerar, excluir));
        VBox.setVgrow(lista, Priority.ALWAYS);
        tela.setPadding(new Insets(15));
        return tela;
    }

    private void executar(AcaoBanco acao) {
        try {
            acao.rodar();
            carregar();
        } catch (SQLException erro) {
            new Alert(Alert.AlertType.ERROR, "Erro no banco: " + erro.getMessage()).showAndWait();
        }
    }

    private void carregar() {
        int selecionado = lista.getSelectionModel().getSelectedIndex();
        try {
            lista.getItems().setAll(dao.listar());
            lista.getSelectionModel().select(selecionado);
        } catch (SQLException erro) {
            new Alert(Alert.AlertType.ERROR, "Erro no banco: " + erro.getMessage()).showAndWait();
        }
    }
}