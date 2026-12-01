package ui;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import modelo.Endereco;
import modelo.Garcom;
import modelo.ItemCardapio;
import modelo.ItemPedido;
import modelo.Mesa;
import modelo.Pedido;
import servico.RestauranteService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Primeira tela: pedidos em aberto (tabela) + detalhes do pedido selecionado
 * (itens, devolução, entrega e pagamento) + diálogo "Novo Pedido".
 * Toda a regra de negócio fica no RestauranteService.
 */
public class AppFX extends Application {

    private final RestauranteService service = new RestauranteService();
    private final ObservableList<Pedido> pedidos = FXCollections.observableArrayList();
    private final ObservableList<ItemPedido> itens = FXCollections.observableArrayList();

    private TableView<Pedido> tabela;
    private ListView<ItemPedido> listaItens;
    private Label tituloDetalhe;
    private Label totalDetalhe;
    private Label status;
    private Button btnAdicionar;
    private Button btnDevolver;
    private Button btnEntregue;
    private Button btnPagar;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setTop(montarTopo());
        root.setCenter(montarTabela());
        root.setRight(montarDetalhe());
        root.setBottom(montarStatus());

        stage.setTitle("Restaurante — Pedidos");
        stage.setScene(new Scene(root, 1080, 600));
        stage.show();

        atualizar();
    }

    // ============================================================
    // Montagem da tela
    // ============================================================
    private Node montarTopo() {
        Label titulo = new Label("Pedidos em aberto");
        titulo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label hoje = new Label("Hoje: " + RestauranteService.diaDaSemanaHoje());

        Button btnNovo = new Button("+ Novo Pedido");
        btnNovo.setDefaultButton(true);
        btnNovo.setOnAction(e -> novoPedido());

        javafx.scene.layout.Region espaco = new javafx.scene.layout.Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox topo = new HBox(12, titulo, espaco, hoje, btnNovo);
        topo.setAlignment(Pos.CENTER_LEFT);
        topo.setPadding(new Insets(12));
        return topo;
    }

    private Node montarTabela() {
        tabela = new TableView<>(pedidos);
        tabela.setPlaceholder(new Label("Nenhum pedido em aberto."));

        tabela.getColumns().add(coluna("#", 50, p -> String.valueOf(p.getId())));
        tabela.getColumns().add(coluna("Cliente", 160, p -> p.getCliente().getNome()));
        tabela.getColumns().add(coluna("Tipo", 110, p ->
                p.getMesa() != null ? "Mesa " + p.getMesa().getNumero() : "Entrega"));
        tabela.getColumns().add(coluna("Atendente", 170, p -> p.getAtendente().getNome()));
        tabela.getColumns().add(coluna("Total", 90, p -> moeda(p.calcularTotal())));
        tabela.getColumns().add(coluna("Entregue", 80, p -> p.isEntregue() ? "Sim" : "Não"));

        tabela.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, novo) -> mostrarDetalhe());

        BorderPane.setMargin(tabela, new Insets(0, 0, 0, 12));
        return tabela;
    }

    private TableColumn<Pedido, String> coluna(String titulo, double largura, Function<Pedido, String> valor) {
        TableColumn<Pedido, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(largura);
        c.setCellValueFactory(cd -> new ReadOnlyStringWrapper(valor.apply(cd.getValue())));
        return c;
    }

    private Node montarDetalhe() {
        tituloDetalhe = new Label("Selecione um pedido");
        tituloDetalhe.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        listaItens = new ListView<>(itens);
        listaItens.setPlaceholder(new Label("Sem itens."));
        listaItens.setCellFactory(lv -> new ListCell<ItemPedido>() {
            @Override
            protected void updateItem(ItemPedido ip, boolean vazio) {
                super.updateItem(ip, vazio);
                if (vazio || ip == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                String texto = ip.getItem().getNome() + " — " + moeda(ip.getItem().getPreco());
                if (ip.isDevolvido()) {
                    texto += "   [DEVOLVIDO: " + ip.getMotivoDevolucao() + "]";
                    setStyle("-fx-opacity: 0.55;");
                } else {
                    setStyle("");
                }
                setText(texto);
            }
        });
        VBox.setVgrow(listaItens, Priority.ALWAYS);

        totalDetalhe = new Label("");
        totalDetalhe.setStyle("-fx-font-weight: bold;");

        btnAdicionar = new Button("Adicionar item");
        btnDevolver = new Button("Devolver item selecionado");
        btnEntregue = new Button("Marcar entregue/servido");
        btnPagar = new Button("Emitir nota e pagar");
        btnAdicionar.setOnAction(e -> adicionarItem());
        btnDevolver.setOnAction(e -> devolverItem());
        btnEntregue.setOnAction(e -> marcarEntregue());
        btnPagar.setOnAction(e -> pagar());

        for (Button b : new Button[]{btnAdicionar, btnDevolver, btnEntregue, btnPagar}) {
            b.setMaxWidth(Double.MAX_VALUE);
        }

        VBox caixa = new VBox(10, tituloDetalhe, listaItens, totalDetalhe,
                btnAdicionar, btnDevolver, btnEntregue, btnPagar);
        caixa.setPadding(new Insets(0, 12, 12, 12));
        caixa.setPrefWidth(400);
        return caixa;
    }

    private Node montarStatus() {
        status = new Label("Pronto.");
        HBox barra = new HBox(status);
        barra.setPadding(new Insets(6, 12, 6, 12));
        barra.setStyle("-fx-border-color: #cccccc; -fx-border-width: 1 0 0 0;");
        return barra;
    }

    // ============================================================
    // Atualização da tela
    // ============================================================
    private Pedido pedidoSelecionado() {
        return tabela.getSelectionModel().getSelectedItem();
    }

    private void atualizar() {
        Pedido selecionado = pedidoSelecionado();
        int idSelecionado = selecionado != null ? selecionado.getId() : -1;

        pedidos.setAll(service.getPedidosAtivos());
        tabela.refresh();

        if (idSelecionado >= 0) {
            for (Pedido p : pedidos) {
                if (p.getId() == idSelecionado) {
                    tabela.getSelectionModel().select(p);
                    break;
                }
            }
        }
        mostrarDetalhe();
    }

    private void mostrarDetalhe() {
        Pedido p = pedidoSelecionado();
        itens.clear();
        boolean temPedido = p != null;

        btnAdicionar.setDisable(!temPedido);
        btnDevolver.setDisable(!temPedido);
        btnPagar.setDisable(!temPedido);
        btnEntregue.setDisable(!temPedido || p.isEntregue());

        if (!temPedido) {
            tituloDetalhe.setText("Selecione um pedido");
            totalDetalhe.setText("");
            return;
        }
        itens.addAll(p.getItens());
        tituloDetalhe.setText("Pedido #" + p.getId() + " — " + p.getCliente().getNome());
        String total = "Total: " + moeda(p.calcularTotal());
        if (p.isEntregue()) {
            total += "   •   Atendimento: " + p.calcularTempoAtendimento() + " min";
        }
        totalDetalhe.setText(total);
    }

    // ============================================================
    // Ações
    // ============================================================
    private void novoPedido() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Novo pedido");
        dialog.setHeaderText("Dados do pedido");
        ButtonType criar = new ButtonType("Criar pedido", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(criar, ButtonType.CANCEL);

        TextField nome = new TextField();
        nome.setPromptText("Nome do cliente");

        ToggleGroup grupo = new ToggleGroup();
        RadioButton rbMesa = new RadioButton("Mesa");
        RadioButton rbEntrega = new RadioButton("Entrega a domicílio");
        rbMesa.setToggleGroup(grupo);
        rbEntrega.setToggleGroup(grupo);
        rbMesa.setSelected(true);

        // --- Mesa e garçom ---
        List<Mesa> livres = new ArrayList<>();
        for (Mesa m : service.getMesas()) {
            if (!m.isOcupada()) livres.add(m);
        }
        ComboBox<Mesa> cbMesa = new ComboBox<>(FXCollections.observableArrayList(livres));
        cbMesa.setPromptText("Mesa livre");
        cbMesa.setConverter(new StringConverter<Mesa>() {
            @Override
            public String toString(Mesa m) {
                return m == null ? "" : "Mesa " + m.getNumero() + " — " + service.nomeRegiaoDaMesa(m);
            }

            @Override
            public Mesa fromString(String s) {
                return null;
            }
        });

        ComboBox<Garcom> cbGarcom = new ComboBox<>();
        cbGarcom.setPromptText("Garçom");
        cbGarcom.setConverter(new StringConverter<Garcom>() {
            @Override
            public String toString(Garcom g) {
                return g == null ? "" : g.getNome() + (g.isExclusivoBebida() ? " (só bebidas)" : "");
            }

            @Override
            public Garcom fromString(String s) {
                return null;
            }
        });
        cbMesa.valueProperty().addListener((obs, antiga, nova) -> {
            List<Garcom> doSalao = nova == null ? new ArrayList<Garcom>() : service.getGarconsDaMesa(nova);
            cbGarcom.getItems().setAll(doSalao);
            if (!doSalao.isEmpty()) cbGarcom.getSelectionModel().selectFirst();
        });

        // --- Endereço (entrega) ---
        TextField rua = new TextField();
        rua.setPromptText("Rua");
        TextField numero = new TextField();
        numero.setPromptText("Número");
        TextField bairro = new TextField();
        bairro.setPromptText("Bairro");

        cbMesa.disableProperty().bind(rbEntrega.selectedProperty());
        cbGarcom.disableProperty().bind(rbEntrega.selectedProperty());
        rua.disableProperty().bind(rbMesa.selectedProperty());
        numero.disableProperty().bind(rbMesa.selectedProperty());
        bairro.disableProperty().bind(rbMesa.selectedProperty());

        Label erro = new Label("");
        erro.setStyle("-fx-text-fill: #c0392b;");

        GridPane grade = new GridPane();
        grade.setHgap(10);
        grade.setVgap(8);
        grade.setPadding(new Insets(10));
        int linha = 0;
        grade.add(new Label("Cliente:"), 0, linha);
        grade.add(nome, 1, linha++);
        grade.add(rbMesa, 0, linha++, 2, 1);
        grade.add(new Label("Mesa:"), 0, linha);
        grade.add(cbMesa, 1, linha++);
        grade.add(new Label("Garçom:"), 0, linha);
        grade.add(cbGarcom, 1, linha++);
        grade.add(rbEntrega, 0, linha++, 2, 1);
        grade.add(new Label("Rua:"), 0, linha);
        grade.add(rua, 1, linha++);
        grade.add(new Label("Número:"), 0, linha);
        grade.add(numero, 1, linha++);
        grade.add(new Label("Bairro:"), 0, linha);
        grade.add(bairro, 1, linha++);
        grade.add(new Label("Atendente: " + service.getTelefonista().getNome()), 0, linha++, 2, 1);
        grade.add(erro, 0, linha, 2, 1);
        dialog.getDialogPane().setContent(grade);

        // O pedido é criado dentro do filtro: se der erro, o diálogo NÃO fecha.
        final Pedido[] criado = new Pedido[1];
        Button botaoCriar = (Button) dialog.getDialogPane().lookupButton(criar);
        botaoCriar.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                Pedido novo;
                if (rbMesa.isSelected()) {
                    if (cbMesa.getValue() == null) throw new IllegalArgumentException("Escolha uma mesa.");
                    if (cbGarcom.getValue() == null) throw new IllegalArgumentException("Escolha um garçom.");
                    novo = service.criarPedidoMesa(nome.getText(), cbGarcom.getValue(), cbMesa.getValue());
                } else {
                    if (rua.getText().trim().isEmpty() || bairro.getText().trim().isEmpty()) {
                        throw new IllegalArgumentException("Preencha rua, número e bairro.");
                    }
                    int num;
                    try {
                        num = Integer.parseInt(numero.getText().trim());
                    } catch (NumberFormatException ex) {
                        throw new IllegalArgumentException("O número do endereço deve ser numérico.");
                    }
                    Endereco endereco = new Endereco(rua.getText().trim(), num, bairro.getText().trim());
                    novo = service.criarPedidoEntrega(nome.getText(), service.getTelefonista(), endereco);
                }
                criado[0] = novo;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                erro.setText(ex.getMessage());
                ev.consume();
            }
        });

        dialog.showAndWait();

        if (criado[0] != null) {
            atualizar();
            tabela.getSelectionModel().select(criado[0]);
            status.setText("Pedido #" + criado[0].getId() + " criado para " + criado[0].getCliente().getNome() + ".");
        }
    }

    private void adicionarItem() {
        Pedido p = pedidoSelecionado();
        if (p == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Adicionar item");
        dialog.setHeaderText("Cardápio de hoje (" + RestauranteService.diaDaSemanaHoje() + ")");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ListView<ItemCardapio> lista = new ListView<>(FXCollections.observableArrayList(service.getCardapio()));
        lista.setPrefHeight(220);
        lista.setCellFactory(lv -> new ListCell<ItemCardapio>() {
            @Override
            protected void updateItem(ItemCardapio item, boolean vazio) {
                super.updateItem(item, vazio);
                if (vazio || item == null) {
                    setText(null);
                    setDisable(false);
                    return;
                }
                boolean disponivel = service.itemDisponivelHoje(item);
                setText(item.getNome() + " — " + moeda(item.getPreco())
                        + (disponivel ? "" : "   (indisponível hoje: " + item.getDiaDisponivel() + ")"));
                setDisable(!disponivel);
            }
        });
        dialog.getDialogPane().setContent(lista);

        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.setDisable(true);
        lista.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, novo) -> ok.setDisable(novo == null));

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == ButtonType.OK) {
            ItemCardapio escolhido = lista.getSelectionModel().getSelectedItem();
            try {
                service.adicionarItem(p, escolhido);
                status.setText("Item '" + escolhido.getNome() + "' adicionado ao pedido #" + p.getId() + ".");
                atualizar();
            } catch (IllegalStateException ex) {
                mostrarErro(ex.getMessage());
            }
        }
    }

    private void devolverItem() {
        Pedido p = pedidoSelecionado();
        if (p == null) return;
        ItemPedido item = listaItens.getSelectionModel().getSelectedItem();
        if (item == null) {
            mostrarInfo("Selecione um item da lista para devolver.");
            return;
        }
        int indice = itens.indexOf(item);

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Devolução");
        dialog.setHeaderText("Devolver: " + item.getItem().getNome());
        dialog.setContentText("Motivo:");
        Optional<String> motivo = dialog.showAndWait();
        if (!motivo.isPresent()) return;

        if (motivo.get().trim().isEmpty()) {
            mostrarErro("Informe o motivo da devolução.");
            return;
        }
        try {
            service.registrarDevolucao(p, indice, motivo.get().trim());
            status.setText("Devolução registrada no pedido #" + p.getId() + ".");
            atualizar();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            mostrarErro(ex.getMessage());
        }
    }

    private void marcarEntregue() {
        Pedido p = pedidoSelecionado();
        if (p == null) return;
        try {
            service.marcarEntregue(p);
            status.setText("Pedido #" + p.getId() + " marcado como entregue/servido.");
            atualizar();
        } catch (IllegalStateException ex) {
            mostrarErro(ex.getMessage());
        }
    }

    private void pagar() {
        Pedido p = pedidoSelecionado();
        if (p == null) return;

        List<String> formas = service.getNomesFormasPagamento();
        ChoiceDialog<String> dialog = new ChoiceDialog<>(formas.get(0), formas);
        dialog.setTitle("Pagamento");
        dialog.setHeaderText("Pedido #" + p.getId() + " — total " + moeda(p.calcularTotal()));
        dialog.setContentText("Forma de pagamento:");
        Optional<String> forma = dialog.showAndWait();
        if (!forma.isPresent()) return;

        try {
            boolean aprovado = service.pagar(p, service.criarFormaPagamento(forma.get()));
            if (aprovado) {
                status.setText("Pedido #" + p.getId() + " pago (" + forma.get() + ").");
                mostrarInfo("Pagamento aprovado! Pedido #" + p.getId() + " encerrado.");
            } else {
                mostrarErro("Pagamento recusado. O pedido continua em aberto.");
            }
            atualizar();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            mostrarErro(ex.getMessage());
        }
    }

    // ============================================================
    // Utilitários
    // ============================================================
    private static String moeda(double valor) {
        return String.format("R$ %.2f", valor);
    }

    private void mostrarErro(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensagem, ButtonType.OK);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    private void mostrarInfo(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION, mensagem, ButtonType.OK);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
