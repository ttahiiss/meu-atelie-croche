package com.atelie;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

public class ProdutoDetalheTela {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    // 10.0 -> "10", 10.5 -> "10,5", 10.25 -> "10,25"
    private static final DecimalFormat FORMATO = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(BRASIL));

    private final ProdutoDAO dao = new ProdutoDAO();
    private final FioDAO fioDao = new FioDAO();
    private final ConfiguracaoDAO configDao = new ConfiguracaoDAO();
    private final FotoDAO fotoDao = new FotoDAO();

    // pasta (na raiz do projeto, como o atelie.db) para onde as fotos são copiadas
    private static final Path PASTA_FOTOS = Path.of("fotos");

    private final Produto produto;      // o que está sendo editado (novo ou do banco)
    private final Runnable aoVoltar;    // a ProdutoAba decide o que é "voltar"

    // true quando algo mudou depois de abrir ou salvar; usado no aviso do "← Produtos"
    private boolean alterado = false;

    // ---- carrossel de fotos ----
    private final List<Foto> fotos = new ArrayList<>();
    private int fotoAtual = 0;
    private final ImageView imagem = new ImageView();
    private final Label textoSemFoto = new Label();
    private final Label textoContador = new Label();
    private final Label marcaCapa = new Label("★ Capa");
    private final Button botaoAnterior = new Button("‹");
    private final Button botaoProximo = new Button("›");
    private final Button botaoAdicionarFoto = new Button("+ Foto");
    private final Button botaoTornarCapa = new Button("Tornar capa");
    private final Button botaoRemoverFoto = new Button("Remover foto");

    // ---- parte de cima ----
    private final TextField campoNome = new TextField();
    private final TextField campoCobrado = new TextField();
    private final TextField campoValorHora = new TextField();
    private final TextField campoMargem = new TextField();

    private final Label textoLucro = new Label();
    private final Label textoTempo = new Label();
    private final Label textoMateriais = new Label();
    private final Label textoMinimo = new Label();
    private final Label textoSugerido = new Label();
    private final Label textoStatus = new Label();
    private final Button botaoExcluir = new Button("Excluir");

    // ---- parte de baixo: fios ----
    private final ComboBox<Fio> comboFio = new ComboBox<>();
    private final TextField campoGramas = new TextField();
    private final ListView<FioUsado> listaFios = new ListView<>();

    // ---- parte de baixo: materiais ----
    private final TextField campoMaterialNome = new TextField();
    private final TextField campoMaterialValor = new TextField();
    private final ListView<Material> listaMateriais = new ListView<>();

    // ---- parte de baixo: descrição ----
    private final TextField campoTamanho = new TextField();
    private final TextField campoPeso = new TextField();
    private final TextField campoAgulha = new TextField();
    private final TextField campoHoras = new TextField();
    private final TextField campoMinutos = new TextField();
    private final TextArea campoReceita = new TextArea();

    // produto == null significa produto novo
    public ProdutoDetalheTela(Produto produto, Runnable aoVoltar) {
        this.produto = produto != null ? produto : new Produto("");
        this.aoVoltar = aoVoltar;
    }

    public Parent criar() {
        configurarCampos();
        carregar();

        VBox conteudo = new VBox(20,
                barraDeCima(),
                parteDeCima(),
                new Separator(),
                titulo("Descrição"), secaoDescricao(),
                titulo("Fios"), secaoFios(),
                titulo("Materiais"), secaoMateriais(),
                titulo("Receita"), campoReceita);
        conteudo.setPadding(new Insets(16));

        ScrollPane rolagem = new ScrollPane(conteudo);
        rolagem.setFitToWidth(true);

        // qualquer mudança marca como alterado, recalcula o preço e tira o "Salvo ✓"
        // (os listeners entram depois do carregar(), senão abrir já contaria como alteração)
        for (TextField campo : new TextField[]{campoNome, campoCobrado, campoValorHora, campoMargem,
                campoTamanho, campoPeso, campoAgulha, campoHoras, campoMinutos}) {
            campo.textProperty().addListener((obs, antigo, novo) -> alterou());
        }
        campoReceita.textProperty().addListener((obs, antigo, novo) -> alterou());

        recalcular();
        mostrarFoto();
        return rolagem;
    }

    // ---------- montagem da tela ----------

    private HBox barraDeCima() {
        Button voltar = new Button("← Produtos");
        voltar.setOnAction(e -> tentarVoltar());

        campoNome.setPromptText("Nome do produto");
        campoNome.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox.setHgrow(campoNome, Priority.ALWAYS);

        Button salvar = new Button("Salvar");
        salvar.setOnAction(e -> salvar());
        botaoExcluir.setOnAction(e -> excluir());
        botaoExcluir.setDisable(produto.getId() == null);   // não dá para excluir o que nem foi salvo

        HBox barra = new HBox(12, voltar, campoNome, textoStatus, salvar, botaoExcluir);
        barra.setAlignment(Pos.CENTER_LEFT);
        return barra;
    }

    private HBox parteDeCima() {
        // esquerda: carrossel, cobrado e lucro
        GridPane venda = grade();
        venda.addRow(0, new Label("Cobrado (R$)"), campoCobrado);
        venda.addRow(1, new Label("Lucro"), textoLucro);
        VBox esquerda = new VBox(12, carrossel(), venda);

        // direita: custos e preços
        GridPane custos = grade();
        custos.addRow(0, new Label("Tempo"), textoTempo);
        custos.addRow(1, new Label("Materiais (fios + outros)"), textoMateriais);
        custos.addRow(2, new Label("Valor da hora (R$)"), campoValorHora);
        custos.addRow(3, new Label("Margem (%)"), campoMargem);
        custos.addRow(4, new Label("Preço mínimo"), textoMinimo);
        custos.addRow(5, new Label("Preço sugerido"), textoSugerido);

        return new HBox(24, esquerda, custos);
    }

    // quadro da foto com as setas por cima, e embaixo o contador e os botões
    private VBox carrossel() {
        imagem.setFitWidth(320);
        imagem.setFitHeight(240);
        imagem.setPreserveRatio(true);   // mostra a foto inteira, sem esticar

        marcaCapa.setStyle("-fx-background-color: rgba(0,0,0,0.6); -fx-text-fill: white; "
                         + "-fx-padding: 2 6; -fx-background-radius: 4;");
        StackPane.setAlignment(marcaCapa, Pos.TOP_LEFT);
        StackPane.setMargin(marcaCapa, new Insets(8));
        StackPane.setAlignment(botaoAnterior, Pos.CENTER_LEFT);
        StackPane.setAlignment(botaoProximo, Pos.CENTER_RIGHT);
        StackPane.setMargin(botaoAnterior, new Insets(4));
        StackPane.setMargin(botaoProximo, new Insets(4));

        StackPane quadro = new StackPane(textoSemFoto, imagem, marcaCapa, botaoAnterior, botaoProximo);
        quadro.setPrefSize(320, 240);
        quadro.setMinSize(320, 240);
        quadro.setMaxSize(320, 240);
        quadro.setStyle("-fx-background-color: #d9d9d9; -fx-background-radius: 8;");

        botaoAnterior.setOnAction(e -> { fotoAtual--; mostrarFoto(); });
        botaoProximo.setOnAction(e -> { fotoAtual++; mostrarFoto(); });
        botaoAdicionarFoto.setOnAction(e -> adicionarFotos());
        botaoTornarCapa.setOnAction(e -> tornarCapa());
        botaoRemoverFoto.setOnAction(e -> removerFoto());

        HBox botoes = new HBox(8, textoContador, botaoAdicionarFoto, botaoTornarCapa, botaoRemoverFoto);
        botoes.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, quadro, botoes);
    }

    private VBox secaoFios() {
        Button adicionar = new Button("Adicionar");
        Button remover = new Button("Remover");
        adicionar.setOnAction(e -> adicionarFio());
        remover.setOnAction(e -> remover(listaFios));
        return new VBox(8, new HBox(8, comboFio, campoGramas, adicionar), listaFios, remover);
    }

    private VBox secaoMateriais() {
        Button adicionar = new Button("Adicionar");
        Button remover = new Button("Remover");
        adicionar.setOnAction(e -> adicionarMaterial());
        remover.setOnAction(e -> remover(listaMateriais));
        return new VBox(8,
                new HBox(8, campoMaterialNome, campoMaterialValor, adicionar),
                listaMateriais, remover);
    }

    private GridPane secaoDescricao() {
        GridPane descricao = grade();
        descricao.addRow(0, new Label("Tamanho (cm)"), campoTamanho);
        descricao.addRow(1, new Label("Peso (g)"), campoPeso);
        descricao.addRow(2, new Label("Agulha (mm)"), campoAgulha);
        descricao.addRow(3, new Label("Tempo"),
                new HBox(4, campoHoras, new Label("h"), campoMinutos, new Label("min")));
        return descricao;
    }

    // textos de dica, tamanhos e como cada lista mostra seus itens
    private void configurarCampos() {
        for (TextField campo : new TextField[]{campoCobrado, campoValorHora, campoMargem,
                campoTamanho, campoPeso, campoAgulha}) {
            campo.setPrefColumnCount(8);
        }
        campoHoras.setPrefColumnCount(3);
        campoMinutos.setPrefColumnCount(3);
        campoReceita.setPrefRowCount(6);
        campoReceita.setWrapText(true);

        comboFio.setPromptText("Escolha o fio");
        comboFio.setOnShowing(e -> carregarFiosDoCombo());   // busca na hora de abrir: pega fios recém-cadastrados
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
        campoGramas.setPromptText("gramas");
        campoMaterialNome.setPromptText("ex.: olhos");
        campoMaterialValor.setPromptText("R$");

        listaFios.setPrefHeight(110);
        listaMateriais.setPrefHeight(110);
        mostrarComo(listaFios, f -> String.format(BRASIL, "%s: %s g = %s",
                f.getNomeFio(), FORMATO.format(f.getGramas()), dinheiro(f.custo())));
        mostrarComo(listaMateriais, m -> m.getNome() + ": " + dinheiro(m.getValor()));
    }

    // ---------- dados ----------

    // preenche os campos com o produto (ou com as configurações, se for novo)
    private void carregar() {
        campoNome.setText(produto.getNome());
        campoCobrado.setText(numero(produto.getPrecoCobrado()));
        campoTamanho.setText(numero(produto.getTamanho()));
        campoPeso.setText(numero(produto.getPeso()));
        campoAgulha.setText(numero(produto.getAgulha()));
        Integer minutos = produto.getMinutos();
        campoHoras.setText(minutos == null ? "" : String.valueOf(minutos / 60));
        campoMinutos.setText(minutos == null ? "" : String.valueOf(minutos % 60));
        campoReceita.setText(produto.getReceita() == null ? "" : produto.getReceita());
        try {
            if (produto.getId() == null) {
                campoValorHora.setText(numero(configDao.valorHora()));
                campoMargem.setText(numero(configDao.margem()));
            } else {
                campoValorHora.setText(numero(produto.getValorHora()));
                campoMargem.setText(numero(produto.getMargem()));
                listaFios.getItems().setAll(dao.listarFiosUsados(produto.getId()));
                listaMateriais.getItems().setAll(dao.listarMateriais(produto.getId()));
                fotos.addAll(fotoDao.listar(produto.getId()));   // a capa vem primeiro
            }
        } catch (SQLException e) {
            aviso("Erro ao abrir o produto: " + e.getMessage());
        }
    }

    private void carregarFiosDoCombo() {
        try {
            comboFio.getItems().setAll(fioDao.listar());
        } catch (SQLException e) {
            aviso("Erro ao carregar os fios: " + e.getMessage());
        }
    }

    private void adicionarFio() {
        Fio fio = comboFio.getValue();
        if (fio == null) {
            aviso("Escolha um fio.");
            return;
        }
        try {
            double gramas = lerNumero(campoGramas);
            listaFios.getItems().add(new FioUsado(fio.getId(), fio.getNome(), fio.valorPorGrama(), gramas));
            campoGramas.clear();
            alterou();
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
            listaMateriais.getItems().add(new Material(nome, lerNumero(campoMaterialValor)));
            campoMaterialNome.clear();
            campoMaterialValor.clear();
            alterou();
        } catch (NumberFormatException e) {
            aviso("Digite o valor do material.");
        }
    }

    private <T> void remover(ListView<T> lista) {
        T item = lista.getSelectionModel().getSelectedItem();
        if (item == null) {
            aviso("Selecione um item da lista.");
            return;
        }
        lista.getItems().remove(item);
        alterou();
    }

    // chamado a cada mudança feita na tela
    private void alterou() {
        alterado = true;
        textoStatus.setText("");   // tira o "Salvo ✓"
        recalcular();
    }

    private void recalcular() {
        Integer minutos = minutosTotais();
        double valorHora = numeroOuZero(campoValorHora);
        double custoMateriais = CalculoPreco.custoFios(listaFios.getItems())
                              + CalculoPreco.custoMateriais(listaMateriais.getItems());
        double minimo = CalculoPreco.minimo(listaFios.getItems(), listaMateriais.getItems(), minutos, valorHora);

        textoTempo.setText(tempo(minutos));
        textoMateriais.setText(dinheiro(custoMateriais));
        textoMinimo.setText(dinheiro(minimo));
        textoSugerido.setText(dinheiro(CalculoPreco.sugerido(minimo, numeroOuZero(campoMargem))));

        if (campoCobrado.getText().isBlank()) {
            textoLucro.setText("-");
            textoLucro.setStyle("");
            return;
        }
        double lucro = numeroOuZero(campoCobrado) - minimo;
        textoLucro.setText(dinheiro(lucro));
        textoLucro.setStyle(lucro < 0
                ? "-fx-text-fill: red; -fx-font-weight: bold;"
                : "-fx-text-fill: green; -fx-font-weight: bold;");
    }

    // horas e minutos dos campos viram minutos; os dois vazios = sem tempo (null)
    private Integer minutosTotais() {
        if (campoHoras.getText().isBlank() && campoMinutos.getText().isBlank()) {
            return null;
        }
        return (int) Math.round(numeroOuZero(campoHoras) * 60 + numeroOuZero(campoMinutos));
    }

    // devolve true se salvou (o aviso do "← Produtos" precisa saber)
    private boolean salvar() {
        String nome = campoNome.getText().trim();
        if (nome.isEmpty()) {
            aviso("Preencha o nome do produto.");
            return false;
        }
        try {
            // lê tudo primeiro; só mexe no produto se todos os números estiverem certos
            Double cobrado = numeroOpcional(campoCobrado);
            Double valorHora = numeroOpcional(campoValorHora);
            Double margem = numeroOpcional(campoMargem);
            Double tamanho = numeroOpcional(campoTamanho);
            Double peso = numeroOpcional(campoPeso);
            Double agulha = numeroOpcional(campoAgulha);
            if (!campoHoras.getText().isBlank()) lerNumero(campoHoras);       // só confere
            if (!campoMinutos.getText().isBlank()) lerNumero(campoMinutos);   // só confere

            produto.setNome(nome);
            produto.setPrecoCobrado(cobrado);
            produto.setValorHora(valorHora);
            produto.setMargem(margem);
            produto.setTamanho(tamanho);
            produto.setPeso(peso);
            produto.setAgulha(agulha);
            produto.setMinutos(minutosTotais());
            produto.setReceita(campoReceita.getText().isBlank() ? null : campoReceita.getText());

            dao.salvar(produto, listaFios.getItems(), listaMateriais.getItems());   // se for novo, o DAO preenche o id
            alterado = false;
            botaoExcluir.setDisable(false);
            mostrarFoto();   // produto novo: agora já tem id, então libera o "+ Foto"
            textoStatus.setText("Salvo ✓");
            textoStatus.setStyle("-fx-text-fill: green;");
            return true;
        } catch (NumberFormatException e) {
            aviso("Confira os números digitados.");
        } catch (SQLException e) {
            aviso("Erro no banco: " + e.getMessage());
        }
        return false;
    }

    // "← Produtos": se tem alteração não salva, pergunta antes de sair
    private void tentarVoltar() {
        if (!alterado) {
            aoVoltar.run();
            return;
        }
        ButtonType botaoSalvar = new ButtonType("Salvar");
        ButtonType botaoDescartar = new ButtonType("Descartar");
        ButtonType botaoCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert pergunta = new Alert(Alert.AlertType.CONFIRMATION,
                "Você mudou este produto e não salvou. O que fazer?",
                botaoSalvar, botaoDescartar, botaoCancelar);
        pergunta.setHeaderText("Alterações não salvas");

        ButtonType escolha = pergunta.showAndWait().orElse(botaoCancelar);
        if (escolha == botaoSalvar) {
            if (salvar()) {          // se não conseguiu salvar, fica na tela para corrigir
                aoVoltar.run();
            }
        } else if (escolha == botaoDescartar) {
            aoVoltar.run();          // a lista recarrega do banco, então o que não foi salvo some
        }
        // Cancelar: não faz nada, continua na tela
    }

    private void excluir() {
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "Excluir \"" + produto.getNome() + "\"? Os fios, materiais e fotos dele também serão apagados.");
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                dao.excluir(produto.getId());   // o banco apaga as linhas de foto (ON DELETE CASCADE)
                for (Foto f : fotos) {
                    apagarArquivo(f);           // ...mas os arquivos na pasta fotos/ é a gente que apaga
                }
                aoVoltar.run();
            } catch (SQLException e) {
                aviso("Erro ao excluir: " + e.getMessage());
            }
        }
    }

    // ---------- fotos ----------
    // As fotos são gravadas na hora (não esperam o Salvar), porque o arquivo já foi copiado.

    // atualiza o carrossel: imagem, contador, capa e quais botões podem ser usados
    private void mostrarFoto() {
        boolean salvo = produto.getId() != null;
        boolean temFoto = !fotos.isEmpty();
        fotoAtual = Math.max(0, Math.min(fotoAtual, fotos.size() - 1));   // não deixa sair da lista

        if (temFoto) {
            Foto foto = fotos.get(fotoAtual);
            // carrega já no tamanho do quadro (economiza memória) e em segundo plano (não trava a tela)
            Image img = new Image(new File(foto.getCaminho()).toURI().toString(), 640, 480, true, true, true);
            imagem.setImage(img);
            textoSemFoto.setText("Foto não encontrada");
            textoSemFoto.visibleProperty().bind(img.errorProperty());   // só aparece se a imagem falhar
            marcaCapa.setVisible(foto.isCapa());
            textoContador.setText((fotoAtual + 1) + " / " + fotos.size());
        } else {
            imagem.setImage(null);
            textoSemFoto.visibleProperty().unbind();
            textoSemFoto.setVisible(true);
            textoSemFoto.setText(salvo ? "Sem fotos" : "Salve o produto para adicionar fotos");
            marcaCapa.setVisible(false);
            textoContador.setText("");
        }
        botaoAnterior.setVisible(fotos.size() > 1);
        botaoProximo.setVisible(fotos.size() > 1);
        botaoAnterior.setDisable(fotoAtual == 0);
        botaoProximo.setDisable(fotoAtual >= fotos.size() - 1);
        botaoAdicionarFoto.setDisable(!salvo);   // a foto precisa do id do produto
        botaoTornarCapa.setDisable(!temFoto || fotos.get(fotoAtual).isCapa());
        botaoRemoverFoto.setDisable(!temFoto);
    }

    private void adicionarFotos() {
        FileChooser escolher = new FileChooser();
        escolher.setTitle("Escolha as fotos");
        escolher.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imagens", "*.png", "*.jpg", "*.jpeg", "*.PNG", "*.JPG", "*.JPEG"));
        List<File> arquivos = escolher.showOpenMultipleDialog(imagem.getScene().getWindow());
        if (arquivos == null) {
            return;   // cancelou
        }
        for (File arquivo : arquivos) {
            Path copia = null;
            try {
                copia = copiarParaPasta(arquivo);
                Foto foto = new Foto(produto.getId(), copia.toString());
                fotoDao.inserir(foto);   // se for a primeira, o DAO já marca como capa
                fotos.add(foto);
                fotoAtual = fotos.size() - 1;   // mostra a que acabou de entrar
            } catch (IOException e) {
                aviso("Não consegui copiar " + arquivo.getName() + ": " + e.getMessage());
            } catch (SQLException e) {
                apagarCaminho(copia);   // não deixa arquivo sobrando sem linha no banco
                aviso("Erro no banco ao adicionar foto: " + e.getMessage());
            }
        }
        mostrarFoto();
    }

    // copia para fotos/<id do produto>_<hora em milissegundos>.<extensão>; o nome nunca repete
    private Path copiarParaPasta(File original) throws IOException {
        Files.createDirectories(PASTA_FOTOS);
        String nome = original.getName();
        String extensao = nome.substring(nome.lastIndexOf('.')).toLowerCase();
        Path destino;
        do {
            destino = PASTA_FOTOS.resolve(produto.getId() + "_" + System.currentTimeMillis() + extensao);
        } while (Files.exists(destino));   // duas fotos no mesmo milissegundo: tenta de novo
        return Files.copy(original.toPath(), destino);
    }

    private void tornarCapa() {
        Foto escolhida = fotos.get(fotoAtual);
        try {
            fotoDao.definirCapa(escolhida);
            for (Foto f : fotos) {
                f.setCapa(f == escolhida);
            }
            mostrarFoto();
        } catch (SQLException e) {
            aviso("Erro ao definir a capa: " + e.getMessage());
        }
    }

    private void removerFoto() {
        Foto foto = fotos.get(fotoAtual);
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION, "Remover esta foto do produto?");
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            fotoDao.excluir(foto.getId());
            apagarArquivo(foto);
            fotos.remove(foto);
            // se apagou a capa, a próxima foto vira capa (assim sempre tem uma)
            if (foto.isCapa() && !fotos.isEmpty()) {
                fotoDao.definirCapa(fotos.get(0));
                fotos.get(0).setCapa(true);
            }
            mostrarFoto();
        } catch (SQLException e) {
            aviso("Erro ao remover a foto: " + e.getMessage());
        }
    }

    private void apagarArquivo(Foto foto) {
        apagarCaminho(Path.of(foto.getCaminho()));
    }

    // se não der para apagar o arquivo, só segue: a foto já saiu do banco
    private void apagarCaminho(Path caminho) {
        if (caminho == null) {
            return;
        }
        try {
            Files.deleteIfExists(caminho);
        } catch (IOException e) {
            System.out.println("Não consegui apagar " + caminho + ": " + e.getMessage());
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
        grade.setHgap(12);
        grade.setVgap(10);
        return grade;
    }

    private Label titulo(String texto) {
        Label label = new Label(texto);
        label.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        return label;
    }

    // aceita vírgula ou ponto
    private double lerNumero(TextField campo) {
        return Double.parseDouble(campo.getText().trim().replace(",", "."));
    }

    private Double numeroOpcional(TextField campo) {
        return campo.getText().isBlank() ? null : lerNumero(campo);
    }

    private double numeroOuZero(TextField campo) {
        try {
            return lerNumero(campo);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // para colocar num campo: null vira vazio
    private String numero(Double valor) {
        return valor == null ? "" : FORMATO.format(valor);
    }

    private String tempo(Integer minutos) {
        if (minutos == null) {
            return "-";
        }
        return (minutos / 60) + "h " + (minutos % 60) + "min";
    }

    private String dinheiro(double valor) {
        return String.format(BRASIL, "R$ %.2f", valor);
    }

    private void aviso(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem).showAndWait();
    }
}
