package com.atelie;

import java.sql.SQLException;
import java.util.function.Function;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

public class ProdutoTela {

    private final ProdutoDAO dao = new ProdutoDAO();
    private final FioDAO fioDao = new FioDAO();
    private final ConfiguracaoDAO configDao = new ConfiguracaoDAO();

    private final ListView<Produto> listaProdutos = new ListView<>();
    private Produto selecionado = null;

    // 1. descrição
    private final TextField campoNome = new TextField();
    private final TextField campoTamanho = new TextField();
    private final TextField campoPeso = new TextField();
    private final TextField campoAgulha = new TextField();
    private final TextField campoHoras = new TextField();
    private final TextField campoMinutos = new TextField();
    private final TextArea campoReceita = new TextArea();

    // 2. fios usados
    private final ComboBox<Fio> comboFio = new ComboBox<>();
    private final TextField campoGramas = new TextField();
    private final ListView<FioUsado> listaFios = new ListView<>();

    // 3. materiais
    private final TextField campoMaterialNome = new TextField();
    private final TextField campoMaterialValor = new TextField();
    private final ListView<Material> listaMateriais = new ListView<>();

    // 4. preço
    private final TextField campoValorHora = new TextField();
    private final TextField campoMargem = new TextField();
    private final TextField campoPrecoCobrado = new TextField();
    private final Label textoMinimo = new Label();
    private final Label textoSugerido = new Label();
    private final Label textoLucro = new Label();

    public Parent criar() {
        mostrarComo(listaProdutos, Produto::getNome);
        mostrarComo(listaFios, f -> String.format("%s: %.0f g = R$ %.2f",
                f.getNomeFio(), f.getGramas(), f.custo()));
        mostrarComo(listaMateriais, m -> String.format("%s: R$ %.2f", m.getNome(), m.getValor()));

        comboFio.setConverter(new StringConverter<Fio>() {
            @Override
            public String toString(Fio fio) {
                return fio == null ? "" : fio.getNome();
            }
            @Override
            public Fio fromString(String texto) {
                return null;
            }
        });
        comboFio.setOnShowing(e -> carregarFios());
        comboFio.setPromptText("Escolha o fio");
        campoGramas.setPromptText("gramas");
        campoMaterialNome.setPromptText("ex.: olhos");
        campoMaterialValor.setPromptText("R$");
        campoHoras.setPrefColumnCount(3);
        campoMinutos.setPrefColumnCount(3);
        campoReceita.setPrefRowCount(4);
        listaFios.setPrefHeight(100);
        listaMateriais.setPrefHeight(100);

        listaProdutos.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, produto) -> abrir(produto));

        for (TextField campo : new TextField[]{campoHoras, campoMinutos,
                campoValorHora, campoMargem, campoPrecoCobrado}) {
            campo.textProperty().addListener((obs, antigo, novo) -> recalcular());
        }

        // lado esquerdo: lista de peças
        Button novaPeca = new Button("Nova peça");
        Button excluirPeca = new Button("Excluir peça");
        novaPeca.setOnAction(e -> limpar());
        excluirPeca.setOnAction(e -> excluir());
        VBox esquerda = new VBox(8, listaProdutos, new HBox(8, novaPeca, excluirPeca));
        VBox.setVgrow(listaProdutos, Priority.ALWAYS);
        esquerda.setPrefWidth(250);

        // grupo 1
        GridPane descricao = grade();
        descricao.addRow(0, new Label("Nome *"), campoNome);
        descricao.addRow(1, new Label("Tamanho (cm)"), campoTamanho);
        descricao.addRow(2, new Label("Peso (g)"), campoPeso);
        descricao.addRow(3, new Label("Agulha (mm)"), campoAgulha);
        descricao.addRow(4, new Label("Tempo"),
                new HBox(4, campoHoras, new Label("h"), campoMinutos, new Label("min")));
        descricao.addRow(5, new Label("Receita"), campoReceita);

        // grupo 2
        Button adicionarFio = new Button("Adicionar");
        Button removerFio = new Button("Remover");
        adicionarFio.setOnAction(e -> adicionarFio());
        removerFio.setOnAction(e -> remover(listaFios));
        VBox fios = new VBox(8, new HBox(8, comboFio, campoGramas, adicionarFio), listaFios, removerFio);

        // grupo 3
        Button adicionarMaterial = new Button("Adicionar");
        Button removerMaterial = new Button("Remover");
        adicionarMaterial.setOnAction(e -> adicionarMaterial());
        removerMaterial.setOnAction(e -> remover(listaMateriais));
        VBox materiais = new VBox(8,
                new HBox(8, campoMaterialNome, campoMaterialValor, adicionarMaterial),
                listaMateriais, removerMaterial);

        // grupo 4
        GridPane preco = grade();
        preco.addRow(0, new Label("Valor da hora (R$)"), campoValorHora);
        preco.addRow(1, new Label("Margem (%)"), campoMargem);
        preco.addRow(2, new Label("Preço mínimo"), textoMinimo);
        preco.addRow(3, new Label("Preço sugerido"), textoSugerido);
        preco.addRow(4, new Label("Preço cobrado (R$)"), campoPrecoCobrado);
        preco.addRow(5, new Label("Lucro"), textoLucro);

        Button salvar = new Button("Salvar peça");
        salvar.setOnAction(e -> salvar());

        VBox ficha = new VBox(12,
                titulo("1. Descrição"), descricao,
                titulo("2. Fios usados"), fios,
                titulo("3. Materiais"), materiais,
                titulo("4. Preço"), preco,
                salvar);
        ficha.setPadding(new Insets(0, 16, 16, 0));
        ScrollPane rolagem = new ScrollPane(ficha);
        rolagem.setFitToWidth(true);

        HBox raiz = new HBox(16, esquerda, rolagem);
        raiz.setPadding(new Insets(16));
        HBox.setHgrow(rolagem, Priority.ALWAYS);

        atualizarLista();
        limpar();
        return raiz;
    }

    private void abrir(Produto p) {
        if (p == null) {
            return;
        }
        selecionado = p;
        campoNome.setText(p.getNome());
        campoTamanho.setText(texto(p.getTamanho()));
        campoPeso.setText(texto(p.getPeso()));
        campoAgulha.setText(texto(p.getAgulha()));
        Integer minutos = p.getMinutos();
        campoHoras.setText(minutos == null ? "" : String.valueOf(minutos / 60));
        campoMinutos.setText(minutos == null ? "" : String.valueOf(minutos % 60));
        campoReceita.setText(p.getReceita() == null ? "" : p.getReceita());
        campoValorHora.setText(texto(p.getValorHora()));
        campoMargem.setText(texto(p.getMargem()));
        campoPrecoCobrado.setText(texto(p.getPrecoCobrado()));
        try {
            listaFios.getItems().setAll(dao.listarFiosUsados(p.getId()));
            listaMateriais.getItems().setAll(dao.listarMateriais(p.getId()));
        } catch (SQLException e) {
            aviso("Erro ao abrir a peça: " + e.getMessage());
        }
        recalcular();
    }

    private void limpar() {
        selecionado = null;
        listaProdutos.getSelectionModel().clearSelection();
        for (TextField campo : new TextField[]{campoNome, campoTamanho, campoPeso, campoAgulha,
                campoHoras, campoMinutos, campoGramas, campoMaterialNome,
                campoMaterialValor, campoPrecoCobrado}) {
            campo.clear();
        }
        campoReceita.clear();
        listaFios.getItems().clear();
        listaMateriais.getItems().clear();
        try {
            campoValorHora.setText(texto(configDao.valorHora()));
            campoMargem.setText(texto(configDao.margem()));
        } catch (SQLException e) {
            aviso("Erro ao ler as configurações: " + e.getMessage());
        }
        recalcular();
    }

    private void adicionarFio() {
        Fio fio = comboFio.getValue();
        if (fio == null) {
            aviso("Escolha um fio.");
            return;
        }
        try {
            double gramas = numero(campoGramas);
            listaFios.getItems().add(new FioUsado(fio.getId(), fio.getNome(), fio.valorPorGrama(), gramas));
            campoGramas.clear();
            recalcular();
        } catch (NumberFormatException e) {
            aviso("Digite quantas gramas foram usadas.");
        }
    }

    private void adicionarMaterial() {
        String nome = campoMaterialNome.getText().trim();
        if (nome.isEmpty()) {
            aviso("Digite o nome do material.");
            return;
        }
        try {
            listaMateriais.getItems().add(new Material(nome, numero(campoMaterialValor)));
            campoMaterialNome.clear();
            campoMaterialValor.clear();
            recalcular();
        } catch (NumberFormatException e) {
            aviso("Digite o valor do material.");
        }
    }

    private <T> void remover(ListView<T> lista) {
        T item = lista.getSelectionModel().getSelectedItem();
        if (item != null) {
            lista.getItems().remove(item);
            recalcular();
        }
    }

    private void recalcular() {
        double valorHora = numeroOuZero(campoValorHora);
        double margem = numeroOuZero(campoMargem);
        double minimo = CalculoPreco.minimo(listaFios.getItems(), listaMateriais.getItems(),
                minutosTotais(), valorHora);
        textoMinimo.setText(dinheiro(minimo));
        textoSugerido.setText(dinheiro(CalculoPreco.sugerido(minimo, margem)));

        if (campoPrecoCobrado.getText().isBlank()) {
            textoLucro.setText("-");
            textoLucro.setStyle("");
            return;
        }
        double lucro = numeroOuZero(campoPrecoCobrado) - minimo;
        textoLucro.setText(dinheiro(lucro));
        textoLucro.setStyle(lucro < 0
                ? "-fx-text-fill: red; -fx-font-weight: bold;"
                : "-fx-text-fill: green;");
    }

    private Integer minutosTotais() {
        if (campoHoras.getText().isBlank() && campoMinutos.getText().isBlank()) {
            return null;
        }
        return (int) Math.round(numeroOuZero(campoHoras) * 60 + numeroOuZero(campoMinutos));
    }

    private void salvar() {
        String nome = campoNome.getText().trim();
        if (nome.isEmpty()) {
            aviso("Preencha o nome da peça.");
            return;
        }
        try {
            Produto p = new Produto(nome);
            if (selecionado != null) {
                p.setId(selecionado.getId());
            }
            p.setTamanho(numeroOpcional(campoTamanho));
            p.setPeso(numeroOpcional(campoPeso));
            p.setAgulha(numeroOpcional(campoAgulha));
            p.setMinutos(minutosTotais());
            p.setReceita(campoReceita.getText().isBlank() ? null : campoReceita.getText());
            p.setValorHora(numeroOpcional(campoValorHora));
            p.setMargem(numeroOpcional(campoMargem));
            p.setPrecoCobrado(numeroOpcional(campoPrecoCobrado));

            dao.salvar(p, listaFios.getItems(), listaMateriais.getItems());
            atualizarLista();
            limpar();
        } catch (NumberFormatException e) {
            aviso("Confira os números digitados.");
        } catch (SQLException e) {
            aviso("Erro no banco: " + e.getMessage());
        }
    }

    private void excluir() {
        if (selecionado == null) {
            aviso("Selecione uma peça na lista.");
            return;
        }
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "Excluir \"" + selecionado.getNome() + "\"? Os fios e materiais dela também serão apagados.");
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                dao.excluir(selecionado.getId());
                atualizarLista();
                limpar();
            } catch (SQLException e) {
                aviso("Erro ao excluir: " + e.getMessage());
            }
        }
    }

    private void atualizarLista() {
        try {
            listaProdutos.getItems().setAll(dao.listar());
        } catch (SQLException e) {
            aviso("Erro ao carregar as peças: " + e.getMessage());
        }
    }

    private void carregarFios() {
        try {
            comboFio.getItems().setAll(fioDao.listar());
        } catch (SQLException e) {
            aviso("Erro ao carregar os fios: " + e.getMessage());
        }
    }

    // ---------- ajudantes ----------

    private <T> void mostrarComo(ListView<T> lista, Function<T, String> comoTexto) {
        lista.setCellFactory(l -> new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean vazio) {
                super.updateItem(item, vazio);
                setText(vazio || item == null ? null : comoTexto.apply(item));
            }
        });
    }

    private GridPane grade() {
        GridPane grade = new GridPane();
        grade.setHgap(8);
        grade.setVgap(8);
        return grade;
    }

    private Label titulo(String texto) {
        Label label = new Label(texto);
        label.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        return label;
    }

    private double numero(TextField campo) {
        return Double.parseDouble(campo.getText().trim().replace(",", "."));
    }

    private Double numeroOpcional(TextField campo) {
        return campo.getText().isBlank() ? null : numero(campo);
    }

    private double numeroOuZero(TextField campo) {
        try {
            return numero(campo);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String texto(Object valor) {
        return valor == null ? "" : valor.toString();
    }

    private String dinheiro(double valor) {
        return String.format("R$ %.2f", valor);
    }

    private void aviso(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem).showAndWait();
    }
}