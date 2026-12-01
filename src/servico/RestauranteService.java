package servico;

import modelo.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Camada de regras de negócio. Não usa Scanner nem System.out para interagir:
 * o Main (console) e a interface gráfica (JavaFX) usam esta mesma classe.
 */
public class RestauranteService {

    public static final String CARTAO = "Cartão";
    public static final String DINHEIRO = "Dinheiro";
    public static final String CHEQUE = "Cheque";

    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Pedido> pedidos = new ArrayList<>();
    private final List<ItemCardapio> cardapio = new ArrayList<>();
    private final List<Regiao> regioes = new ArrayList<>();
    private final List<Mesa> mesas = new ArrayList<>();
    private final List<Garcom> garcons = new ArrayList<>();

    private Telefonista telefonista;
    private Gerente gerente;
    private Manobrista manobrista;
    private Entregador entregador;

    public RestauranteService() {
        popularDadosIniciais();
    }

    // ------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------
    public List<ItemCardapio> getCardapio() { return Collections.unmodifiableList(cardapio); }
    public List<Regiao> getRegioes() { return Collections.unmodifiableList(regioes); }
    public List<Mesa> getMesas() { return Collections.unmodifiableList(mesas); }
    public List<Garcom> getGarcons() { return Collections.unmodifiableList(garcons); }
    public List<Pedido> getPedidos() { return Collections.unmodifiableList(pedidos); }
    public Telefonista getTelefonista() { return telefonista; }

    public List<Pedido> getPedidosAtivos() {
        List<Pedido> ativos = new ArrayList<>();
        for (Pedido p : pedidos) {
            if (!p.isPago()) ativos.add(p);
        }
        return ativos;
    }

    public String nomeRegiaoDaMesa(Mesa mesa) {
        for (Regiao r : regioes) {
            if (r.getMesas().contains(mesa)) return r.getNome();
        }
        return "-";
    }

    /** Garçons alocados à região em que a mesa está. */
    public List<Garcom> getGarconsDaMesa(Mesa mesa) {
        List<Garcom> resultado = new ArrayList<>();
        for (Regiao r : regioes) {
            if (r.getMesas().contains(mesa)) resultado.addAll(r.getGarcons());
        }
        return resultado;
    }

    public static String diaDaSemanaHoje() {
        switch (LocalDate.now().getDayOfWeek()) {
            case MONDAY:    return "Segunda";
            case TUESDAY:   return "Terça";
            case WEDNESDAY: return "Quarta";
            case THURSDAY:  return "Quinta";
            case FRIDAY:    return "Sexta";
            case SATURDAY:  return "Sábado";
            case SUNDAY:    return "Domingo";
            default:        return "";
        }
    }

    public boolean itemDisponivelHoje(ItemCardapio item) {
        return item.verificarDisponibilidade(diaDaSemanaHoje());
    }

    public List<String> getNomesFormasPagamento() {
        return Arrays.asList(CARTAO, DINHEIRO, CHEQUE);
    }

    public FormaPagamento criarFormaPagamento(String nome) {
        if (CARTAO.equals(nome)) return new Cartao();
        if (DINHEIRO.equals(nome)) return new Dinheiro();
        if (CHEQUE.equals(nome)) return new Cheque();
        throw new IllegalArgumentException("Forma de pagamento inválida: " + nome);
    }

    // ------------------------------------------------------------
    // Criação de pedidos
    // ------------------------------------------------------------
    /** Pedido de mesa: o garçom precisa atender a região da mesa. */
    public Pedido criarPedidoMesa(String nomeCliente, Garcom garcom, Mesa mesa) {
        if (mesa.isOcupada()) {
            throw new IllegalStateException("A mesa " + mesa.getNumero() + " já está ocupada.");
        }
        boolean atende = false;
        for (Regiao r : regioes) {
            if (r.garcomAtendeMesa(garcom, mesa)) atende = true;
        }
        if (!atende) {
            throw new IllegalStateException(garcom.getNome() + " não atende a mesa " + mesa.getNumero() + ".");
        }
        Cliente cliente = buscarOuCriarCliente(nomeCliente);
        Pedido pedido = new Pedido(pedidos.size() + 1, cliente, garcom);
        mesa.ocupar(LocalDateTime.now());
        pedido.setMesa(mesa);
        pedidos.add(pedido);
        return pedido;
    }

    /** Pedido de entrega: atendido pela telefonista. */
    public Pedido criarPedidoEntrega(String nomeCliente, Telefonista atendente, Endereco endereco) {
        Cliente cliente = buscarOuCriarCliente(nomeCliente);
        Pedido pedido = new Pedido(pedidos.size() + 1, cliente, atendente);
        pedido.setEnderecoEntrega(endereco);
        pedidos.add(pedido);
        return pedido;
    }

    private Cliente buscarOuCriarCliente(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do cliente não pode ser vazio.");
        }
        String nomeLimpo = nome.trim();
        for (Cliente c : clientes) {
            if (c.getNome().equalsIgnoreCase(nomeLimpo)) return c;
        }
        Cliente novo = new Cliente(clientes.size() + 1, nomeLimpo);
        clientes.add(novo);
        return novo;
    }

    // ------------------------------------------------------------
    // Operações sobre um pedido
    // ------------------------------------------------------------
    public void adicionarItem(Pedido pedido, ItemCardapio item) {
        if (pedido.isPago()) {
            throw new IllegalStateException("O pedido já foi pago.");
        }
        if (!itemDisponivelHoje(item)) {
            throw new IllegalStateException("'" + item.getNome()
                    + "' só está disponível: " + item.getDiaDisponivel() + ".");
        }
        Funcionario atendente = pedido.getAtendente();
        if (atendente instanceof Garcom && ((Garcom) atendente).isExclusivoBebida() && !(item instanceof Bebida)) {
            throw new IllegalStateException(atendente.getNome()
                    + " é garçom exclusivo de bebidas e não pode lançar '" + item.getNome() + "'.");
        }
        pedido.adicionarItem(item);
    }

    public void registrarDevolucao(Pedido pedido, int indiceItem, String motivo) {
        List<ItemPedido> itens = pedido.getItens();
        if (indiceItem < 0 || indiceItem >= itens.size()) {
            throw new IllegalArgumentException("Item inexistente.");
        }
        ItemPedido ip = itens.get(indiceItem);
        if (ip.isDevolvido()) {
            throw new IllegalStateException("Este item já foi devolvido.");
        }
        ip.registrarDevolucao(motivo);
    }

    public void marcarEntregue(Pedido pedido) {
        if (pedido.isEntregue()) {
            throw new IllegalStateException("Este pedido já foi marcado como entregue/servido.");
        }
        pedido.registrarEntrega(LocalDateTime.now());
    }

    /** Emite a nota e processa o pagamento. Retorna true se o pagamento foi aprovado. */
    public boolean pagar(Pedido pedido, FormaPagamento pagamento) {
        if (pedido.isPago()) {
            throw new IllegalStateException("O pedido já foi pago.");
        }
        if (pedido.getItens().isEmpty()) {
            throw new IllegalStateException("Não é possível emitir nota de um pedido sem itens.");
        }
        if (!pedido.isEntregue()) {
            pedido.registrarEntrega(LocalDateTime.now());
        }

        List<Pedido> lista = new ArrayList<>();
        lista.add(pedido);
        Nota nota = new Nota(pedido.getCliente(), lista);

        boolean aprovado = nota.emitirNota(pagamento, gerente, manobrista);
        if (!aprovado) {
            return false;
        }
        pedido.setPago(true);

        // Pedido de entrega: o entregador recebe a rota
        if (pedido.getEnderecoEntrega() != null) {
            System.out.println("\n[SISTEMA]: Acionando entregador...");
            entregador.realizarEntrega(lista);
        }
        return true;
    }

    // ------------------------------------------------------------
    // Relatórios (retornam dados; quem chama decide como exibir)
    // ------------------------------------------------------------

    /** Tempo médio de atendimento (min) por garçom, considerando só pedidos de mesa já entregues. */
    public Map<String, Double> tempoMedioPorGarcom() {
        Map<String, Long> soma = new LinkedHashMap<>();
        Map<String, Integer> qtd = new LinkedHashMap<>();
        for (Pedido p : pedidos) {
            if (!(p.getAtendente() instanceof Garcom) || !p.isEntregue()) continue;
            String nome = p.getAtendente().getNome();
            soma.merge(nome, p.calcularTempoAtendimento(), Long::sum);
            qtd.merge(nome, 1, Integer::sum);
        }
        Map<String, Double> medias = new LinkedHashMap<>();
        for (String nome : soma.keySet()) {
            medias.put(nome, (double) soma.get(nome) / qtd.get(nome));
        }
        return medias;
    }

    /** Quantidade de devoluções por item do cardápio. */
    public Map<String, Integer> itensDevolvidos() {
        Map<String, Integer> contagem = new LinkedHashMap<>();
        for (Pedido p : pedidos) {
            for (ItemPedido ip : p.getItens()) {
                if (ip.isDevolvido()) {
                    contagem.merge(ip.getItem().getNome(), 1, Integer::sum);
                }
            }
        }
        return contagem;
    }

    // ------------------------------------------------------------
    // Dados iniciais
    // ------------------------------------------------------------
    private void popularDadosIniciais() {
        cardapio.add(new Prato("Filé Mal Passado", 50.0, ItemCardapio.TODOS, "Mal Passado"));
        cardapio.add(new Bebida("Suco de Laranja", 10.0, ItemCardapio.TODOS, true));
        cardapio.add(new Prato("Feijoada", 40.0, "Sábado", "Bem Passado"));
        cardapio.add(new Prato("Risoto", 35.0, "Quarta", "Ao Ponto"));

        Garcom carlos = new Garcom(10, "Carlos Silva", false);
        Garcom marina = new Garcom(11, "Marina Costa", false);
        Garcom diego = new Garcom(12, "Diego Alves", true); // só bebidas
        garcons.add(carlos);
        garcons.add(marina);
        garcons.add(diego);

        Regiao salao = new Regiao("Salão");
        Regiao varanda = new Regiao("Varanda");
        for (int i = 1; i <= 10; i++) {
            Mesa mesa = new Mesa(i);
            mesas.add(mesa);
            if (i <= 5) salao.adicionarMesa(mesa);
            else varanda.adicionarMesa(mesa);
        }
        salao.adicionarGarcom(carlos);
        varanda.adicionarGarcom(marina);
        varanda.adicionarGarcom(diego);
        regioes.add(salao);
        regioes.add(varanda);

        telefonista = new Telefonista(5, "Fernanda (Telefonista)");
        gerente = new Gerente(2, "Roberto (Gerente)");
        manobrista = new Manobrista(3, "José (Manobrista)");
        entregador = new Entregador(4, "Pedro (Entregador)", true);
    }
}
