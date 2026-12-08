package com.atelie;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ResumoAnoTela {

    record Linha(String mes, double entradas, double saidas, double atelie, double saldo) {}

    private final String area;
    private final int ano;
    private final LancamentoDAO dao = new LancamentoDAO();

    public ResumoAnoTela(String area, int ano) {
        this.area = area;
        this.ano = ano;
    }

    public void mostrar() {
        TableView<Linha> tabela = new TableView<>();
        tabela.getColumns().add(coluna("Mês", Linha::mes));
        tabela.getColumns().add(coluna("Entradas", l -> dinheiro(l.entradas())));
        tabela.getColumns().add(coluna("Saídas", l -> dinheiro(l.saidas())));
        if (ehPessoal()) {
            tabela.getColumns().add(coluna("Saldo do ateliê", l -> dinheiro(l.atelie())));
        }
        tabela.getColumns().add(coluna("Saldo", l -> dinheiro(l.saldo())));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        try {
            Map<String, double[]> daArea = dao.totaisPorMes(ano, area);
            Map<String, double[]> doAtelie = new HashMap<>();
            if (ehPessoal()) {
                doAtelie = dao.totaisPorMes(ano, "atelie");
            }

            DateTimeFormatter formato = DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("pt-BR"));
            double totalEntradas = 0;
            double totalSaidas = 0;
            double totalAtelie = 0;

            for (int m = 1; m <= 12; m++) {
                String chave = YearMonth.of(ano, m).toString();
                double[] t = daArea.getOrDefault(chave, new double[]{0, 0});
                double[] a = doAtelie.getOrDefault(chave, new double[]{0, 0});
                double atelie = a[0] - a[1];

                String nome = YearMonth.of(ano, m).format(formato);
                nome = nome.substring(0, 1).toUpperCase() + nome.substring(1);

                tabela.getItems().add(new Linha(nome, t[0], t[1], atelie, t[0] - t[1] + atelie));
                totalEntradas += t[0];
                totalSaidas += t[1];
                totalAtelie += atelie;
            }
            tabela.getItems().add(new Linha("TOTAL DO ANO", totalEntradas, totalSaidas,
                    totalAtelie, totalEntradas - totalSaidas + totalAtelie));
        } catch (SQLException e) {
            new Alert(Alert.AlertType.WARNING, "Erro ao montar o resumo: " + e.getMessage()).showAndWait();
            return;
        }

        String titulo = "Resumo de " + ano + (ehPessoal() ? " - Pessoal" : " - Ateliê");
        Label cabecalho = new Label(titulo);
        cabecalho.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        VBox raiz = new VBox(12, cabecalho, tabela);
        raiz.setPadding(new Insets(16));
        VBox.setVgrow(tabela, Priority.ALWAYS);

        Stage janela = new Stage();
        janela.setTitle(titulo);
        janela.setScene(new Scene(raiz, 700, 520));
        janela.show();
    }

    private boolean ehPessoal() {
        return area.equals("pessoal");
    }

    private TableColumn<Linha, String> coluna(String titulo, Function<Linha, String> valor) {
        TableColumn<Linha, String> col = new TableColumn<>(titulo);
        col.setCellValueFactory(d -> new SimpleObjectProperty<>(valor.apply(d.getValue())));
        return col;
    }

    private String dinheiro(double valor) {
        return String.format("R$ %.2f", valor);
    }
}