package com.atelie;

import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

// Conteúdo da aba Produtos: mostra a lista ou os detalhes, um de cada vez.
public class ProdutoAba {

    private final StackPane raiz = new StackPane();
    private final ProdutoListaTela lista = new ProdutoListaTela(this::abrir);
    private Parent telaLista;

    public Parent criar() {
        telaLista = lista.criar();
        raiz.getChildren().setAll(telaLista);
        return raiz;
    }

    // produto == null significa "+ Novo"
    private void abrir(Produto produto) {
        ProdutoDetalheTela detalhe = new ProdutoDetalheTela(produto, this::voltar);
        raiz.getChildren().setAll(detalhe.criar());
    }

    private void voltar() {
        lista.atualizar();
        raiz.getChildren().setAll(telaLista);
    }
}
