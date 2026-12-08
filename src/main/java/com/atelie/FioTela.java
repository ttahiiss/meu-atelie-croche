package com.atelie;

import java.sql.SQLException;
import java.util.function.Function;

import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class FioTela {

    private final FioDAO dao = new FioDAO();
    private final TableView<Fio> tabela = new TableView<>();
    private Fio selecionado = null;

    private final TextField campoNome = new TextField();
    private final TextField campoMarca = new TextField();
    private final TextField campoTex = new TextField();
    private final TextField campoAgulha = new TextField();
    private final TextField campoPeso = new TextField();
    private final TextField campoMetragem = new TextField();
    private final TextField campoPreco = new TextField();

    public Parent criar() {
        tabela.getColumns().add(coluna("Nome", Fio::getNome));
        tabela.getColumns().add(coluna("Marca", Fio::getMarca));
        tabela.getColumns().add(coluna("Peso (g)", Fio::getPeso));
        tabela.getColumns().add(coluna("Preço (R$)", Fio::getPreco));
        tabela.getColumns().add(coluna("R$/g", f -> String.format("%.3f", f.valorPorGrama())));

        tabela.getSelectionModel().selectedItemProperty()
              .addListener((obs, antigo, fio) -> preencherFormulario(fio));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nome *"), campoNome);
        form.addRow(1, new Label("Marca"), campoMarca);
        form.addRow(2, new Label("Tex"), campoTex);
        form.addRow(3, new Label("Agulha (mm)"), campoAgulha);
        form.addRow(4, new Label("Peso (g) *"), campoPeso);
        form.addRow(5, new Label("Metragem (m)"), campoMetragem);
        form.addRow(6, new Label("Preço (R$) *"), campoPreco);

        Button salvar = new Button("Salvar");
        Button novo = new Button("Novo");
        Button excluir = new Button("Excluir");
        salvar.setOnAction(e -> salvar());
        novo.setOnAction(e -> limpar());
        excluir.setOnAction(e -> excluir());
        form.add(new HBox(8, salvar, novo, excluir), 1, 7);

        atualizarTabela();

        HBox raiz = new HBox(16, tabela, form);
        raiz.setPadding(new Insets(16));
        HBox.setHgrow(tabela, Priority.ALWAYS);
        return raiz;
    }

    private <T> TableColumn<Fio, T> coluna(String titulo, Function<Fio, T> valor) {
        TableColumn<Fio, T> col = new TableColumn<>(titulo);
        col.setCellValueFactory(d -> new SimpleObjectProperty<>(valor.apply(d.getValue())));
        return col;
    }

    private void preencherFormulario(Fio fio) {
        selecionado = fio;
        if (fio == null) {
            for (TextField c : new TextField[]{campoNome, campoMarca, campoTex,
                    campoAgulha, campoPeso, campoMetragem, campoPreco}) {
                c.clear();
            }
            return;
        }
        campoNome.setText(fio.getNome());
        campoMarca.setText(texto(fio.getMarca()));
        campoTex.setText(texto(fio.getTex()));
        campoAgulha.setText(texto(fio.getAgulha()));
        campoPeso.setText(texto(fio.getPeso()));
        campoMetragem.setText(texto(fio.getMetragem()));
        campoPreco.setText(texto(fio.getPreco()));
    }

    private void salvar() {
        try {
            String nome = campoNome.getText().trim();
            if (nome.isEmpty()) {
                aviso("Preencha o nome.");
                return;
            }
            Fio fio = new Fio(nome, numero(campoPeso), numero(campoPreco));
            fio.setMarca(campoMarca.getText().isBlank() ? null : campoMarca.getText().trim());
            fio.setTex(campoTex.getText().isBlank() ? null : Integer.parseInt(campoTex.getText().trim()));
            fio.setAgulha(numeroOpcional(campoAgulha));
            fio.setMetragem(numeroOpcional(campoMetragem));

            if (selecionado == null) {
                dao.inserir(fio);
            } else {
                fio.setId(selecionado.getId());
                dao.atualizar(fio);
            }
            limpar();
            atualizarTabela();
        } catch (NumberFormatException e) {
            aviso("Confira os números. Peso e preço são obrigatórios.");
        } catch (SQLException e) {
            aviso("Erro no banco: " + e.getMessage());
        }
    }

    private void excluir() {
        if (selecionado == null) {
            aviso("Selecione um fio na tabela.");
            return;
        }
        try {
            dao.excluir(selecionado.getId());
            limpar();
            atualizarTabela();
        } catch (SQLException e) {
            aviso("Não deu para excluir. O fio pode estar sendo usado em alguma peça.");
        }
    }

    private void limpar() {
        tabela.getSelectionModel().clearSelection();
        preencherFormulario(null);
    }

    private void atualizarTabela() {
        try {
            tabela.getItems().setAll(dao.listar());
        } catch (SQLException e) {
            aviso("Erro ao carregar os fios: " + e.getMessage());
        }
    }

    private double numero(TextField campo) {
        return Double.parseDouble(campo.getText().trim().replace(",", "."));
    }

    private Double numeroOpcional(TextField campo) {
        return campo.getText().isBlank() ? null : numero(campo);
    }

    private String texto(Object valor) {
        return valor == null ? "" : valor.toString();
    }

    private void aviso(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem).showAndWait();
    }
}