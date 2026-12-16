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
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ResumoAnoTela {

    record Linha(String mes, double entradas, double saidas, double atelie, double saldo) {}

    // linha vazia que separa dezembro do total (só para dar respiro visual)
    private static final Linha ESPACO = new Linha("", 0, 0, 0, 0);
    private static final String TOTAL = "TOTAL DO ANO";

    private final String area;
    private int ano;
    private final LancamentoDAO dao = new LancamentoDAO();

    private final TableView<Linha> tabela = new TableView<>();
    private final Label cabecalho = new Label();
    private final Stage janela = new Stage();

    public ResumoAnoTela(String area, int ano) {
        this.area = area;
        this.ano = ano;
    }

    public void mostrar() {
        tabela.getColumns().add(coluna("Mês", Linha::mes));
        tabela.getColumns().add(coluna("Entradas", l -> dinheiro(l.entradas())));
        tabela.getColumns().add(coluna("Saídas", l -> dinheiro(l.saidas())));
        if (ehPessoal()) {
            tabela.getColumns().add(coluna("Saldo do ateliê", l -> dinheiro(l.atelie())));
        }
        tabela.getColumns().add(coluna("Saldo", l -> dinheiro(l.saldo())));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        // estilo por linha: o total em negrito com fundo, o espaço sem nada
        tabela.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Linha linha, boolean vazio) {
                super.updateItem(linha, vazio);
                if (!vazio && linha != null && TOTAL.equals(linha.mes())) {
                    setStyle("-fx-font-weight: bold; -fx-background-color: #e6e6e6;");
                } else if (linha == ESPACO) {
                    setStyle("-fx-background-color: transparent;");
                    setMouseTransparent(true);   // não dá para selecionar o espaço
                } else {
                    setStyle("");
                    setMouseTransparent(false);
                }
            }
        });

        Button anterior = new Button("◀");
        Button proximo = new Button("▶");
        anterior.setOnAction(e -> carregar(ano - 1));
        proximo.setOnAction(e -> carregar(ano + 1));

        cabecalho.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox topo = new HBox(12, anterior, cabecalho, proximo);
        topo.setAlignment(Pos.CENTER_LEFT);

        VBox raiz = new VBox(12, topo, tabela);
        raiz.setPadding(new Insets(16));
        VBox.setVgrow(tabela, Priority.ALWAYS);

        janela.setScene(new Scene(raiz, 700, 520));
        carregar(ano);
        janela.show();
    }

    private void carregar(int novoAno) {
        try {
            Map<String, double[]> daArea = dao.totaisPorMes(novoAno, area);
            Map<String, double[]> doAtelie = new HashMap<>();
            if (ehPessoal()) {
                doAtelie = dao.totaisPorMes(novoAno, "atelie");
            }

            DateTimeFormatter formato = DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("pt-BR"));
            double totalEntradas = 0;
            double totalSaidas = 0;
            double totalAtelie = 0;

            tabela.getItems().clear();
            for (int m = 1; m <= 12; m++) {
                String chave = YearMonth.of(novoAno, m).toString();
                double[] t = daArea.getOrDefault(chave, new double[]{0, 0});
                double[] a = doAtelie.getOrDefault(chave, new double[]{0, 0});
                double atelie = a[0] - a[1];

                String nome = YearMonth.of(novoAno, m).format(formato);
                nome = nome.substring(0, 1).toUpperCase() + nome.substring(1);

                tabela.getItems().add(new Linha(nome, t[0], t[1], atelie, t[0] - t[1] + atelie));
                totalEntradas += t[0];
                totalSaidas += t[1];
                totalAtelie += atelie;
            }
            tabela.getItems().add(ESPACO);
            tabela.getItems().add(new Linha(TOTAL, totalEntradas, totalSaidas,
                    totalAtelie, totalEntradas - totalSaidas + totalAtelie));

            ano = novoAno;
            String titulo = "Resumo de " + ano + (ehPessoal() ? " - Pessoal" : " - Ateliê");
            cabecalho.setText(titulo);
            janela.setTitle(titulo);
        } catch (SQLException e) {
            new Alert(Alert.AlertType.WARNING, "Erro ao montar o resumo: " + e.getMessage()).showAndWait();
        }
    }

    private boolean ehPessoal() {
        return area.equals("pessoal");
    }

    private TableColumn<Linha, String> coluna(String titulo, Function<Linha, String> valor) {
        TableColumn<Linha, String> col = new TableColumn<>(titulo);
        // a linha de espaço mostra tudo vazio (em vez de "R$ 0,00")
        col.setCellValueFactory(d -> new SimpleObjectProperty<>(
                d.getValue() == ESPACO ? "" : valor.apply(d.getValue())));
        col.setSortable(false);   // ordenar jogaria o total e o espaço no meio dos meses
        return col;
    }

    private String dinheiro(double valor) {
        return String.format("R$ %.2f", valor);
    }
}