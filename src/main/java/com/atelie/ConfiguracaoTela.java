package com.atelie;

import java.sql.SQLException;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class ConfiguracaoTela {

    private final ConfiguracaoDAO dao = new ConfiguracaoDAO();
    private final TextField campoValorHora = new TextField();
    private final TextField campoMargem = new TextField();
    private final Label mensagem = new Label();

    public Parent criar() {
        Button salvar = new Button("Salvar");
        salvar.setOnAction(e -> salvar());

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Valor da hora (R$)"), campoValorHora);
        form.addRow(1, new Label("Margem padrão (%)"), campoMargem);
        form.add(salvar, 1, 2);

        Label dica = new Label("Esses valores vêm preenchidos nas peças novas. Peças já salvas não mudam.");

        carregar();

        VBox tela = new VBox(15, form, dica, mensagem);
        tela.setPadding(new Insets(20));
        return tela;
    }

    private void carregar() {
        try {
            campoValorHora.setText(String.valueOf(dao.valorHora()));
            campoMargem.setText(String.valueOf(dao.margem()));
        } catch (SQLException erro) {
            mensagem.setText("Erro no banco: " + erro.getMessage());
        }
    }

    private void salvar() {
        try {
            double valorHora = Double.parseDouble(campoValorHora.getText().replace(",", "."));
            double margem = Double.parseDouble(campoMargem.getText().replace(",", "."));
            dao.salvar(valorHora, margem);
            mensagem.setText("Salvo! ✅");
        } catch (NumberFormatException erro) {
            mensagem.setText("Digite só números (ex.: 12,50).");
        } catch (SQLException erro) {
            mensagem.setText("Erro no banco: " + erro.getMessage());
        }
    }
}
