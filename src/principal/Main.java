package principal;

import modelo.*;
import servico.RestauranteService;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/** Interface de console. Toda a regra de negócio está em RestauranteService. */
public class Main {

    private static final RestauranteService service = new RestauranteService();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        int opcao = -1;
        while (opcao != 0) {
            System.out.println("\n--- MENU PRINCIPAL ---");
            System.out.println("1. Fazer Novo Pedido (Mesa ou Entrega)");
            System.out.println("2. Gerenciar Pedido Ativo");
            System.out.println("3. Emitir Relatórios");
            System.out.println("0. Sair");
            opcao = lerInt("Escolha uma opção: ");

            switch (opcao) {
                case 1: fazerPedido(); break;
                case 2: gerenciarPedidoAtivo(); break;
                case 3: emitirRelatorios(); break;
                case 0: System.out.println("Saindo..."); break;
                default: System.out.println("Opção inválida!");
            }
        }
    }

    // ============================================================
    // Leitura segura de dados
    // ============================================================
    private static int lerInt(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String linha = scanner.nextLine().trim();
            try {
                return Integer.parseInt(linha);
            } catch (NumberFormatException e) {
                System.out.println("Digite um número válido.");
            }
        }
    }

    private static String lerTexto(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String linha = scanner.nextLine().trim();
            if (!linha.isEmpty()) return linha;
            System.out.println("Este campo não pode ficar vazio.");
        }
    }

    // ============================================================
    // 1. FAZER PEDIDO
    // ============================================================
    private static void fazerPedido() {
        String nomeCliente = lerTexto("Nome do Cliente: ");

        System.out.println("\nTipo de pedido:");
        System.out.println("1. Mesa");
        System.out.println("2. Entrega a domicílio");
        int tipo = lerInt("Opção: ");

        try {
            if (tipo == 1) {
                Mesa mesa = escolherMesa();
                if (mesa == null) return;
                Garcom garcom = escolherGarcomDaMesa(mesa);
                Pedido p = service.criarPedidoMesa(nomeCliente, garcom, mesa);
                System.out.println("Pedido #" + p.getId() + " criado para " + p.getCliente().getNome()
                        + " na Mesa " + mesa.getNumero() + " (atendido por " + garcom.getNome() + ")!");
            } else if (tipo == 2) {
                String rua = lerTexto("Rua: ");
                int numero = lerInt("Número: ");
                String bairro = lerTexto("Bairro: ");
                Endereco endereco = new Endereco(rua, numero, bairro);
                Pedido p = service.criarPedidoEntrega(nomeCliente, service.getTelefonista(), endereco);
                System.out.println("Pedido #" + p.getId() + " criado para ENTREGA em: "
                        + endereco.getEnderecoCompleto() + " (atendido por " + service.getTelefonista().getNome() + ")");
            } else {
                System.out.println("Tipo de pedido inválido.");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    private static Garcom escolherGarcomDaMesa(Mesa mesa) {
        List<Garcom> garcons = service.getGarconsDaMesa(mesa);
        if (garcons.size() == 1) return garcons.get(0);

        System.out.println("\n--- GARÇONS DA REGIÃO " + service.nomeRegiaoDaMesa(mesa).toUpperCase() + " ---");
        for (int i = 0; i < garcons.size(); i++) {
            Garcom g = garcons.get(i);
            System.out.println((i + 1) + ". " + g.getNome() + (g.isExclusivoBebida() ? " (só bebidas)" : ""));
        }
        while (true) {
            int esc = lerInt("Escolha o garçom: ");
            if (esc >= 1 && esc <= garcons.size()) return garcons.get(esc - 1);
            System.out.println("Garçom inválido.");
        }
    }

    private static Mesa escolherMesa() {
        System.out.println("\n--- MESAS ---");
        for (Mesa m : service.getMesas()) {
            System.out.println("Mesa " + m.getNumero() + " (" + service.nomeRegiaoDaMesa(m) + ")"
                    + (m.isOcupada() ? " [OCUPADA]" : " [livre]"));
        }
        int numero = lerInt("Número da mesa (0 para cancelar): ");
        if (numero == 0) return null;
        for (Mesa m : service.getMesas()) {
            if (m.getNumero() == numero) {
                if (m.isOcupada()) {
                    System.out.println("❌ A mesa " + numero + " está ocupada.");
                    return null;
                }
                return m;
            }
        }
        System.out.println("❌ Mesa inexistente.");
        return null;
    }

    // ============================================================
    // 2. GERENCIAR PEDIDO ATIVO
    // ============================================================
    private static void gerenciarPedidoAtivo() {
        List<Pedido> ativos = service.getPedidosAtivos();
        if (ativos.isEmpty()) {
            System.out.println("Nenhum pedido em aberto.");
            return;
        }

        System.out.println("\n--- PEDIDOS ATIVOS ---");
        for (int i = 0; i < ativos.size(); i++) {
            Pedido p = ativos.get(i);
            String tipo = p.getMesa() != null ? "Mesa " + p.getMesa().getNumero() : "Entrega";
            System.out.println((i + 1) + ". Pedido #" + p.getId() + " - " + p.getCliente().getNome() + " (" + tipo + ")");
        }
        int escolha = lerInt("Escolha o pedido (0 para voltar): ");
        if (escolha <= 0 || escolha > ativos.size()) return;
        Pedido pedido = ativos.get(escolha - 1);

        int subOpcao = -1;
        while (subOpcao != 0) {
            System.out.println("\n--- PEDIDO #" + pedido.getId() + " (" + pedido.getCliente().getNome() + ") ---");
            System.out.println("1. Adicionar Item");
            System.out.println("2. Registrar Devolução");
            System.out.println("3. Marcar como Entregue/Servido");
            System.out.println("4. Ver Resumo");
            System.out.println("5. Emitir Nota e Pagar");
            System.out.println("0. Voltar");
            subOpcao = lerInt("Opção: ");

            switch (subOpcao) {
                case 1: adicionarItem(pedido); break;
                case 2: registrarDevolucao(pedido); break;
                case 3: marcarEntregue(pedido); break;
                case 4: pedido.exibirResumo(); break;
                case 5:
                    if (emitirNota(pedido)) subOpcao = 0;
                    break;
                case 0: break;
                default: System.out.println("Opção inválida!");
            }
        }
    }

    private static void adicionarItem(Pedido pedido) {
        List<ItemCardapio> cardapio = service.getCardapio();
        System.out.println("\n--- CARDÁPIO (Hoje é " + RestauranteService.diaDaSemanaHoje() + ") ---");
        for (int i = 0; i < cardapio.size(); i++) {
            ItemCardapio item = cardapio.get(i);
            String status = service.itemDisponivelHoje(item)
                    ? "DISPONÍVEL"
                    : "INDISPONÍVEL hoje (" + item.getDiaDisponivel() + ")";
            System.out.println((i + 1) + ". " + item.getNome()
                    + " - R$ " + String.format("%.2f", item.getPreco()) + " [" + status + "]");
        }
        int esc = lerInt("Escolha (0 para cancelar): ");
        if (esc < 1 || esc > cardapio.size()) return;

        try {
            service.adicionarItem(pedido, cardapio.get(esc - 1));
            System.out.println("✅ Item adicionado!");
        } catch (IllegalStateException e) {
            System.out.println("❌ ERRO: " + e.getMessage());
        }
    }

    private static void registrarDevolucao(Pedido pedido) {
        List<ItemPedido> itens = pedido.getItens();
        if (itens.isEmpty()) {
            System.out.println("O pedido não tem itens.");
            return;
        }
        System.out.println("\n--- DEVOLUÇÃO ---");
        for (int i = 0; i < itens.size(); i++) {
            String status = itens.get(i).isDevolvido() ? " [JÁ DEVOLVIDO]" : "";
            System.out.println((i + 1) + ". " + itens.get(i).getItem().getNome() + status);
        }
        int esc = lerInt("Escolha o item (0 para cancelar): ");
        if (esc < 1 || esc > itens.size()) return;

        String motivo = lerTexto("Motivo: ");
        try {
            service.registrarDevolucao(pedido, esc - 1, motivo);
            System.out.println("Devolução registrada!");
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    private static void marcarEntregue(Pedido pedido) {
        try {
            service.marcarEntregue(pedido);
            System.out.println("✅ Pedido marcado como entregue/servido. Tempo de atendimento: "
                    + pedido.calcularTempoAtendimento() + " min.");
        } catch (IllegalStateException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    /** Retorna true se o pedido foi pago (e portanto deixa de ser ativo). */
    private static boolean emitirNota(Pedido pedido) {
        System.out.println("\n--- PAGAMENTO ---");
        List<String> formas = service.getNomesFormasPagamento();
        for (int i = 0; i < formas.size(); i++) {
            System.out.println((i + 1) + ". " + formas.get(i));
        }
        int esc = lerInt("Opção: ");
        if (esc < 1 || esc > formas.size()) {
            System.out.println("Forma de pagamento inválida.");
            return false;
        }
        FormaPagamento pagamento = service.criarFormaPagamento(formas.get(esc - 1));

        try {
            return service.pagar(pedido, pagamento);
        } catch (IllegalStateException e) {
            System.out.println("❌ " + e.getMessage());
            return false;
        }
    }

    // ============================================================
    // 3. RELATÓRIOS
    // ============================================================
    private static void emitirRelatorios() {
        System.out.println("\n--- RELATÓRIOS ---");
        if (service.getPedidos().isEmpty()) {
            System.out.println("Nenhum pedido registrado.");
            return;
        }

        System.out.println("\n(a) Tempo Médio de Atendimento por Garçom (pedidos de mesa):");
        Map<String, Double> medias = service.tempoMedioPorGarcom();
        if (medias.isEmpty()) {
            System.out.println("   Sem dados (nenhum pedido entregue ainda).");
        } else {
            for (Map.Entry<String, Double> e : medias.entrySet()) {
                System.out.printf("   %s: %.1f min%n", e.getKey(), e.getValue());
            }
        }

        System.out.println("\n(b) Itens mais devolvidos:");
        Map<String, Integer> devolvidos = service.itensDevolvidos();
        if (devolvidos.isEmpty()) {
            System.out.println("   Nenhum item devolvido.");
        } else {
            for (Map.Entry<String, Integer> e : devolvidos.entrySet()) {
                System.out.println("   " + e.getKey() + ": " + e.getValue() + "x");
            }
        }
    }
}