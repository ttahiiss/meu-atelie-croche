package com.atelie;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class FinanceiroTela {

    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    private final String area;
    private final LancamentoDAO dao = new LancamentoDAO();
    private final CategoriaDAO categoriaDao = new CategoriaDAO();

    private YearMonth mesAtual = YearMonth.now();
    private final Label textoMes = new Label();

    private final TableView<Lancamento> tabela = new TableView<>();
    private final Label textoEntradas = new Label();
    private final Label textoSaidas = new Label();
    private final Label textoSaldo = new Label();
    private final Label textoAtelie = new Label();

    private final TextField campoNome = new TextField();
    private final TextField campoValor = new TextField();
    private final ComboBox<String> comboTipo = new ComboBox<>();
    private final ComboBox<Categoria> comboCategoria = new ComboBox<>();
    private final DatePicker campoData = new DatePicker();
    private final TextField campoParcelas = new TextField("1");

    public FinanceiroTela(String area) {
        this.area = area;
    }

    public Parent criar() {
        // navegação de meses
        Button anterior = new Button("◀");
        Button proximo = new Button("▶");
        anterior.setOnAction(e -> mudarMes(-1));
        proximo.setOnAction(e -> mudarMes(1));
        textoMes.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        textoMes.setMinWidth(220);
        textoMes.setAlignment(Pos.CENTER);
        Button resumo = new Button("Resumo do ano");
        resumo.setOnAction(e -> new ResumoAnoTela(area, mesAtual.getYear()).mostrar());
        HBox navegacao = new HBox(12, anterior, textoMes, proximo, resumo);
        navegacao.setAlignment(Pos.CENTER);

        // tabela
        tabela.getColumns().add(coluna("Data", l -> dataBonita(l.getData())));
        tabela.getColumns().add(coluna("Nome", Lancamento::getNomeExibicao));
        tabela.getColumns().add(coluna("Categoria", Lancamento::getCategoriaNome));
        tabela.getColumns().add(coluna("Tipo", l -> l.isEntrada() ? "Entrada" : "Saída"));
        tabela.getColumns().add(coluna("Valor", l -> dinheiro(l.getValor())));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        HBox totais = new HBox(24, textoEntradas, textoSaidas);
        if (area.equals("pessoal")) {
            totais.getChildren().add(textoAtelie);
        }
        totais.getChildren().add(textoSaldo);
        textoEntradas.setStyle("-fx-font-size: 14px;");
        textoSaidas.setStyle("-fx-font-size: 14px;");

        VBox esquerda = new VBox(12, navegacao, tabela, totais);
        VBox.setVgrow(tabela, Priority.ALWAYS);

        // formulário
        comboTipo.getItems().addAll("Saída", "Entrada");
        comboTipo.setValue("Saída");
        comboCategoria.setPromptText("(sem categoria)");
        campoParcelas.setPrefColumnCount(3);

        Button novaCategoria = new Button("Nova");
        Button renomearCategoria = new Button("Renomear");
        Button excluirCategoria = new Button("Excluir");
        novaCategoria.setOnAction(e -> novaCategoria());
        renomearCategoria.setOnAction(e -> renomearCategoria());
        excluirCategoria.setOnAction(e -> excluirCategoria());

        Button adicionar = new Button("Adicionar");
        Button excluir = new Button("Excluir selecionado");
        adicionar.setOnAction(e -> adicionar());
        excluir.setOnAction(e -> excluir());

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nome *"), campoNome);
        form.addRow(1, new Label("Valor (R$) *"), campoValor);
        form.addRow(2, new Label("Tipo"), comboTipo);
        form.addRow(3, new Label("Categoria"), comboCategoria);
        form.add(new HBox(4, novaCategoria, renomearCategoria, excluirCategoria), 1, 4);
        form.addRow(5, new Label("Data"), campoData);
        form.addRow(6, new Label("Parcelas"), campoParcelas);
        form.add(new HBox(8, adicionar, excluir), 1, 7);

        HBox raiz = new HBox(16, esquerda, form);
        raiz.setPadding(new Insets(16));
        HBox.setHgrow(esquerda, Priority.ALWAYS);

        carregarCategorias();
        atualizar();
        return raiz;
    }

    private void mudarMes(int quantos) {
        mesAtual = mesAtual.plusMonths(quantos);
        atualizar();
    }

    public void atualizar() {
        String nomeMes = mesAtual.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", BRASIL));
        textoMes.setText(nomeMes.substring(0, 1).toUpperCase() + nomeMes.substring(1));
        try {
            List<Lancamento> lista = dao.listar(mesAtual.toString(), area);
            tabela.getItems().setAll(lista);

            double entradas = 0;
            double saidas = 0;
            for (Lancamento l : lista) {
                if (l.isEntrada()) {
                    entradas += l.getValor();
                } else {
                    saidas += l.getValor();
                }
            }
            double saldo = entradas - saidas;
                if (area.equals("pessoal")) {
                double saldoAtelie = dao.saldo(mesAtual.toString(), "atelie");
                textoAtelie.setText("Saldo do ateliê: " + dinheiro(saldoAtelie));
                textoAtelie.setStyle("-fx-font-size: 14px;");
                saldo += saldoAtelie;
            }
            textoEntradas.setText("Entradas: " + dinheiro(entradas));
            textoSaidas.setText("Saídas: " + dinheiro(saidas));
            textoSaldo.setText("Saldo: " + dinheiro(saldo));
            textoSaldo.setStyle(saldo < 0
                    ? "-fx-font-size: 14px; -fx-text-fill: red; -fx-font-weight: bold;"
                    : "-fx-font-size: 14px; -fx-text-fill: green; -fx-font-weight: bold;");
        } catch (SQLException e) {
            aviso("Erro ao carregar os lançamentos: " + e.getMessage());
        }
    }

    private void adicionar() {
        String nome = campoNome.getText().trim();
        if (nome.isEmpty()) {
            aviso("Preencha o nome do lançamento.");
            return;
        }
        try {
            double valor = numero(campoValor);
            int parcelas = campoParcelas.getText().isBlank()
                    ? 1 : Integer.parseInt(campoParcelas.getText().trim());
            if (parcelas < 1) {
                aviso("O número de parcelas precisa ser 1 ou mais.");
                return;
            }
            String tipo = "Entrada".equals(comboTipo.getValue()) ? "entrada" : "saida";

            Lancamento l = new Lancamento(mesAtual.toString(), nome, tipo, valor, area);
            Categoria categoria = comboCategoria.getValue();
            if (categoria != null) {
                l.setCategoriaId(categoria.getId());
            }
            if (campoData.getValue() != null) {
                l.setData(campoData.getValue().toString());
            }

            if (parcelas == 1) {
                dao.inserir(l);
            } else {
                dao.inserirParcelado(l, parcelas);
            }
            campoNome.clear();
            campoValor.clear();
            campoParcelas.setText("1");
            campoData.setValue(null);
            atualizar();
        } catch (NumberFormatException e) {
            aviso("Confira o valor e as parcelas.");
        } catch (SQLException e) {
            aviso("Erro no banco: " + e.getMessage());
        }
    }

    private void excluir() {
        Lancamento l = tabela.getSelectionModel().getSelectedItem();
        if (l == null) {
            aviso("Selecione um lançamento na tabela.");
            return;
        }
        try {
            if (l.getParcelamentoId() == null) {
                if (confirmar("Excluir \"" + l.getNome() + "\"?")) {
                    dao.excluir(l.getId());
                }
            } else {
                ButtonType soEsta = new ButtonType("Só esta parcela");
                ButtonType todas = new ButtonType("Todas as parcelas");
                Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                        "\"" + l.getNome() + "\" é uma compra parcelada. O que você quer excluir?",
                        soEsta, todas, ButtonType.CANCEL);
                Optional<ButtonType> escolha = alerta.showAndWait();
                if (escolha.isPresent() && escolha.get() == soEsta) {
                    dao.excluir(l.getId());
                } else if (escolha.isPresent() && escolha.get() == todas) {
                    dao.excluirParcelamento(l.getParcelamentoId());
                }
            }
            atualizar();
        } catch (SQLException e) {
            aviso("Erro ao excluir: " + e.getMessage());
        }
    }

    // ---------- categorias ----------

    private void carregarCategorias() {
        try {
            comboCategoria.getItems().setAll(categoriaDao.listar(area));
            comboCategoria.setValue(null);
        } catch (SQLException e) {
            aviso("Erro ao carregar as categorias: " + e.getMessage());
        }
    }

    private void novaCategoria() {
        pedirTexto("Nova categoria", "").ifPresent(nome -> {
            try {
                categoriaDao.inserir(new Categoria(nome, area));
                carregarCategorias();
            } catch (SQLException e) {
                aviso("Erro ao criar a categoria: " + e.getMessage());
            }
        });
    }

    private void renomearCategoria() {
        Categoria cat = comboCategoria.getValue();
        if (cat == null) {
            aviso("Escolha a categoria na caixinha primeiro.");
            return;
        }
        pedirTexto("Renomear categoria", cat.getNome()).ifPresent(nome -> {
            try {
                categoriaDao.renomear(cat.getId(), nome);
                carregarCategorias();
                atualizar();
            } catch (SQLException e) {
                aviso("Erro ao renomear: " + e.getMessage());
            }
        });
    }

    private void excluirCategoria() {
        Categoria cat = comboCategoria.getValue();
        if (cat == null) {
            aviso("Escolha a categoria na caixinha primeiro.");
            return;
        }
        if (confirmar("Excluir a categoria \"" + cat.getNome() + "\"?")) {
            try {
                categoriaDao.excluir(cat.getId());
                carregarCategorias();
            } catch (SQLException e) {
                aviso("Não deu para excluir. Essa categoria já tem lançamentos.");
            }
        }
    }

    // ---------- ajudantes ----------

    private TableColumn<Lancamento, String> coluna(String titulo, Function<Lancamento, String> valor) {
        TableColumn<Lancamento, String> col = new TableColumn<>(titulo);
        col.setCellValueFactory(d -> new SimpleObjectProperty<>(valor.apply(d.getValue())));
        return col;
    }

    private Optional<String> pedirTexto(String titulo, String textoInicial) {
        TextInputDialog dialogo = new TextInputDialog(textoInicial);
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(null);
        dialogo.setContentText("Nome:");
        return dialogo.showAndWait().map(String::trim).filter(s -> !s.isEmpty());
    }

    private boolean confirmar(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensagem);
        return alerta.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private String dataBonita(String data) {
        if (data == null) {
            return "";
        }
        return LocalDate.parse(data).format(DateTimeFormatter.ofPattern("dd/MM"));
    }

    private double numero(TextField campo) {
        return Double.parseDouble(campo.getText().trim().replace(",", "."));
    }

    private String dinheiro(double valor) {
        return String.format("R$ %.2f", valor);
    }

    private void aviso(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem).showAndWait();
    }
}