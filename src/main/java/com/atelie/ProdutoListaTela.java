package com.atelie;

import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

public class ProdutoListaTela {

    private static final Locale BRASIL = Locale.of("pt", "BR");

    private final ProdutoDAO dao = new ProdutoDAO();
    private final FotoDAO fotoDao = new FotoDAO();

    // todos os produtos do banco; a pesquisa só escolhe quais deles viram card
    private List<Produto> produtos = new ArrayList<>();
    private Map<Integer, String> fioDeCada = new HashMap<>();
    private Map<Integer, String> capaDeCada = new HashMap<>();

    // imagens já carregadas, por caminho: a pesquisa refaz os cards a cada tecla,
    // e assim não precisa ler as fotos do disco de novo toda vez
    private final Map<String, Image> imagensCarregadas = new HashMap<>();

    private final TextField campoPesquisa = new TextField();
    private final VBox cards = new VBox(10);

    // o que fazer ao abrir um produto (null = novo); quem decide é a ProdutoAba
    private final Consumer<Produto> aoAbrir;

    public ProdutoListaTela(Consumer<Produto> aoAbrir) {
        this.aoAbrir = aoAbrir;
    }

    public Parent criar() {
        // linha de cima: título, botão e pesquisa
        Label titulo = new Label("Produtos");
        titulo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Button novo = new Button("+ Novo");
        novo.setOnAction(e -> aoAbrir.accept(null));

        campoPesquisa.setPromptText("Pesquisar pelo nome");
        campoPesquisa.textProperty().addListener((obs, antigo, novoTexto) -> mostrarCards());

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        HBox topo = new HBox(12, titulo, novo, espaco, campoPesquisa);
        topo.setAlignment(Pos.CENTER_LEFT);

        // cards com rolagem
        cards.setPadding(new Insets(4));
        ScrollPane rolagem = new ScrollPane(cards);
        rolagem.setFitToWidth(true);

        VBox raiz = new VBox(16, topo, rolagem);
        raiz.setPadding(new Insets(16));
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        atualizar();
        return raiz;
    }

    // busca no banco e redesenha (a ProdutoAba chama ao voltar dos detalhes)
    public void atualizar() {
        try {
            produtos = dao.listar();
            fioDeCada = dao.primeiroFioDeCada();
            capaDeCada = fotoDao.capaDeCada();
            imagensCarregadas.clear();   // a capa pode ter mudado nos detalhes
        } catch (SQLException e) {
            new Alert(Alert.AlertType.WARNING, "Erro ao carregar os produtos: " + e.getMessage()).showAndWait();
        }
        mostrarCards();
    }

    // refaz os cards só com os produtos cujo nome contém o texto pesquisado
    private void mostrarCards() {
        String busca = campoPesquisa.getText().trim().toLowerCase();
        cards.getChildren().clear();
        for (Produto p : produtos) {
            if (p.getNome().toLowerCase().contains(busca)) {
                cards.getChildren().add(card(p));
            }
        }
        if (cards.getChildren().isEmpty()) {
            cards.getChildren().add(new Label("Nenhum produto encontrado."));
        }
    }

    private HBox card(Produto p) {
        // quadrado da foto: a capa, ou o espaço cinza "Foto" se não tiver (ou não achar o arquivo)
        StackPane foto = new StackPane(new Label("Foto"));
        foto.setPrefSize(90, 90);
        foto.setMinSize(90, 90);
        foto.setStyle("-fx-background-color: #d9d9d9; -fx-background-radius: 6;");
        String caminhoCapa = capaDeCada.get(p.getId());
        if (caminhoCapa != null) {
            Image img = imagensCarregadas.computeIfAbsent(caminhoCapa,
                    c -> new Image(new File(c).toURI().toString(), 360, 360, true, true));
            if (!img.isError()) {
                foto.getChildren().setAll(quadrado(img, 90));
            }
        }

        Label nome = new Label(p.getNome());
        nome.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        Label tamanho = new Label("Tamanho: " + (p.getTamanho() == null ? "-" : numero(p.getTamanho()) + " cm"));
        Label fio = new Label("Fio: " + fioDeCada.getOrDefault(p.getId(), "-"));
        Label preco = new Label(dinheiro(p.getPrecoCobrado()));
        preco.setStyle("-fx-font-weight: bold;");

        VBox informacoes = new VBox(4, nome, tamanho, fio, preco);

        HBox card = new HBox(12, foto, informacoes);
        card.setPadding(new Insets(10));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-border-color: #cccccc; "
                    + "-fx-border-radius: 6; -fx-background-radius: 6;");
        card.setCursor(Cursor.HAND);
        card.setOnMouseClicked(e -> aoAbrir.accept(p));
        return card;
    }

    // ---------- ajudantes ----------

    // recorta o meio da imagem num quadrado (como foto de perfil), sem esticar
    private ImageView quadrado(Image img, double lado) {
        double menor = Math.min(img.getWidth(), img.getHeight());
        ImageView vista = new ImageView(img);
        vista.setViewport(new Rectangle2D(
                (img.getWidth() - menor) / 2, (img.getHeight() - menor) / 2, menor, menor));
        vista.setFitWidth(lado);
        vista.setFitHeight(lado);
        vista.setSmooth(true);
        return vista;
    }

    // 0.0 vira "R$ 0,00"; sem preço também mostra R$ 0,00
    private String dinheiro(Double valor) {
        return String.format(BRASIL, "R$ %.2f", valor == null ? 0.0 : valor);
    }

    // 25.0 vira "25" e 25.5 vira "25,5"
    private String numero(double valor) {
        return valor == Math.floor(valor)
                ? String.valueOf((long) valor)
                : String.format(BRASIL, "%.1f", valor);
    }
}
