# Sistema de Gestão de Restaurante - POO

Trabalho prático da disciplina **GCET1065 - Princípios de Orientação a Objetos**.

O projeto consiste no desenvolvimento iterativo e incremental de um sistema para informatizar o processo de negócio de um restaurante, aplicando conceitos de abstração, encapsulamento, herança, polimorfismo, classes abstratas, interfaces e associações.

## 👥 Integrantes do Grupo

* **Alexandre França** - *Foco: Modelagem UML, Núcleo de Pedidos e Cardápio.*
* **Ana Laysa Carvalho** - *Foco: Modelagem UML, Hierarquia de Funcionários e Formas de Pagamento.*

---

## ✨ Funcionalidades

* Pedidos de **mesa** (atendidos por um garçom da região da mesa) e de **entrega** (atendidos pela telefonista).
* Cardápio com disponibilidade por dia da semana (itens "Todos" ou de um dia específico).
* Devolução individual de itens, com motivo; itens devolvidos saem do total.
* Pagamento por **Cartão, Dinheiro ou Cheque** (polimorfismo via `FormaPagamento`).
* Emissão de nota, com acionamento do manobrista (pedidos de mesa) e do entregador (pedidos de entrega).
* Relatórios: tempo médio de atendimento por garçom e itens mais devolvidos.
* Duas interfaces sobre as mesmas regras: **console** e **tela JavaFX**.

## ⚙️ Requisitos e Como Executar

**Pré-requisitos:**
* Java JDK 11 ou superior instalado (para a tela JavaFX, usamos JDK 25 com JavaFX SDK 25).
* Terminal/Console ou uma IDE (VS Code, IntelliJ, Eclipse).

**Passo a passo (versão console):**

1. Clone o repositório:
```bash
git clone https://github.com/seu-usuario/seu-repositorio.git
```
2. Navegue até a pasta do projeto e compile os arquivos Java:
```bash
javac -encoding UTF-8 -d bin src/modelo/*.java src/servico/*.java src/principal/*.java
```
3. Execute o sistema:
```bash
java -cp bin principal.Main
```

*(Nota: se estiver usando uma IDE, basta abrir a pasta do projeto e executar a classe `Main.java`.)*

**Tela JavaFX (opcional):**

1. Baixe o **JavaFX SDK** (https://openjfx.io ou a página de downloads do JavaFX) e extraia em uma pasta simples, sem espaços ou acentos.
2. Compile e execute informando o caminho da pasta `lib` do SDK:
```bash
javac -encoding UTF-8 -d bin --module-path "<caminho-do-javafx>/lib" --add-modules javafx.controls src/modelo/*.java src/servico/*.java src/principal/*.java src/ui/*.java
java -cp bin --module-path "<caminho-do-javafx>/lib" --add-modules javafx.controls ui.AppFX
```
3. No VS Code: adicione os `.jar` de `lib` em *Referenced Libraries* e crie um `launch.json` com `"mainClass": "ui.AppFX"` e `"vmArgs": "--module-path <caminho-do-javafx>/lib --add-modules javafx.controls"`.

## 📌 Premissas e Decisões de Projeto

O documento de regras de negócio apresenta lacunas intencionais. Para a modelagem e codificação, foram adotadas as seguintes premissas:

**Entrega 1**

1. **Devolução de itens:** a regra diz que pratos ou bebidas podem ser devolvidos individualmente. Na Entrega 1 o atributo `devolvido` foi colocado na classe `Pedido`, de forma simplificada.
2. **Atendentes (Garçom e Telefonista):** todo pedido identifica quem o colheu. A classe `Pedido` recebe um objeto do tipo `Funcionario` (polimorfismo). Criamos `Telefonista` herdando de `Funcionario` para atender à regra de pedidos por telefone.
3. **Itens do cardápio:** `ItemCardapio` é uma classe abstrata, instanciada apenas por suas filhas (`Prato` e `Bebida`), garantindo a especialização.
4. **Nota e pagamento:** a classe `Nota` depende da interface `FormaPagamento`. Isso permite processar o pagamento via Cartão, Cheque ou Dinheiro sem que a `Nota` conheça os detalhes de cada um, respeitando o Princípio da Inversão de Dependência.

**Entrega 2 (evoluções e novas decisões)**

1. **`ItemPedido`:** a devolução parcial prevista na Entrega 1 foi implementada. O `Pedido` agora é *composto* por `ItemPedido`, que referencia o `ItemCardapio` e guarda `devolvido` e `motivoDevolucao`. Isso substitui a agregação direta `Pedido` → `ItemCardapio`.
2. **Região:** `Regiao` agrupa mesas e garçons; um pedido de mesa só é aberto por um garçom que atende a região daquela mesa.
3. **Atendimento por tipo de pedido:** pedido de mesa é atendido por um `Garcom`; pedido de entrega, pela `Telefonista`.
4. **Garçom exclusivo de bebidas:** interpretamos o atributo `exclusivoBebida` como a restrição de só lançar bebidas.
5. **Disponibilidade do cardápio:** cada item tem um dia (`"Todos"` ou um dia da semana); itens indisponíveis hoje não podem ser adicionados.
6. **Pagamento:** a nota só é considerada paga se o pagamento for aprovado; caso contrário, o pedido continua em aberto.
7. **Manobrista e entregador:** o gerente aciona o manobrista apenas em pedidos de mesa; em pedidos de entrega, o entregador recebe a rota depois do pagamento.
8. **Tempo de atendimento:** medido da hora do pedido até o momento em que ele é marcado como entregue/servido (ou, na falta disso, até o pagamento).
9. **Serviço central:** as regras de negócio ficam em `RestauranteService`, para que o console e a tela JavaFX reutilizem exatamente o mesmo código.

## 📐 Arquitetura e Diagrama de Classes

O projeto foi dividido nos seguintes pacotes:

* **`modelo`**: contém todas as entidades do sistema (`Cliente`, `Pedido`, `ItemPedido`, `Funcionario`, `Regiao`, `Nota`, etc.).
* **`servico`**: `RestauranteService`, com as regras de negócio (criação de pedidos, itens, devolução, pagamento e relatórios).
* **`principal`**: classe `Main`, interface de console.
* **`ui`**: `AppFX`, interface gráfica em JavaFX.

### Diagrama de Classes (UML)

O diagrama foi elaborado utilizando a ferramenta **Mermaid JS**, garantindo versionamento junto ao código (arquivo `docs/diagrama_uml.mmd`).

```mermaid
classDiagram
    %% ===== Camada de interface =====
    class Main {
        <<console>>
        +main()
    }
    class AppFX {
        <<JavaFX>>
        +start(stage)
    }

    %% ===== Camada de serviço (regras de negócio) =====
    class RestauranteService {
        -clientes: List~Cliente~
        -pedidos: List~Pedido~
        -cardapio: List~ItemCardapio~
        -regioes: List~Regiao~
        -mesas: List~Mesa~
        -garcons: List~Garcom~
        -telefonista: Telefonista
        -gerente: Gerente
        -manobrista: Manobrista
        -entregador: Entregador
        +criarPedidoMesa(nomeCliente: String, garcom: Garcom, mesa: Mesa): Pedido
        +criarPedidoEntrega(nomeCliente: String, atendente: Telefonista, endereco: Endereco): Pedido
        +adicionarItem(pedido: Pedido, item: ItemCardapio): void
        +registrarDevolucao(pedido: Pedido, indiceItem: int, motivo: String): void
        +marcarEntregue(pedido: Pedido): void
        +pagar(pedido: Pedido, pagamento: FormaPagamento): boolean
        +getPedidosAtivos(): List~Pedido~
        +tempoMedioPorGarcom(): Map~String,Double~
        +itensDevolvidos(): Map~String,Integer~
    }

    %% ===== Interface e Pagamento =====
    class FormaPagamento {
        <<interface>>
        +processarPagamento(valor: double): boolean
    }
    class Cartao {
        +processarPagamento(valor: double): boolean
    }
    class Cheque {
        +processarPagamento(valor: double): boolean
    }
    class Dinheiro {
        +processarPagamento(valor: double): boolean
    }
    FormaPagamento <|.. Cartao
    FormaPagamento <|.. Cheque
    FormaPagamento <|.. Dinheiro

    %% ===== Itens do Cardápio =====
    class ItemCardapio {
        <<abstract>>
        -nome: String
        -preco: double
        -diaDisponivel: String
        +ItemCardapio(nome: String, preco: double, diaDisponivel: String)
        +verificarDisponibilidade(diaAtual: String): boolean
    }
    class Prato {
        -pontoCarne: String
    }
    class Bebida {
        -comGelo: boolean
    }
    ItemCardapio <|-- Prato
    ItemCardapio <|-- Bebida

    %% ===== Hierarquia de Funcionários =====
    class Funcionario {
        <<abstract>>
        -id: int
        -nome: String
        +Funcionario(id: int, nome: String)
    }
    class Garcom {
        -exclusivoBebida: boolean
        +Garcom(id: int, nome: String, exclusivoBebida: boolean)
        +isExclusivoBebida(): boolean
    }
    class Telefonista {
        +Telefonista(id: int, nome: String)
    }
    class Entregador {
        -rotaAtual: String
        -disponivel: boolean
        +Entregador(id: int, nome: String, disponivel: boolean)
        +realizarEntrega(pedidos: List~Pedido~): void
    }
    class Gerente {
        +ordenarBuscarAutomovel(manobrista: Manobrista, cliente: Cliente): void
    }
    class Manobrista {
        +buscarAutomovel(cliente: Cliente): void
    }
    Funcionario <|-- Garcom
    Funcionario <|-- Telefonista
    Funcionario <|-- Entregador
    Funcionario <|-- Gerente
    Funcionario <|-- Manobrista

    %% ===== Estrutura física e localização =====
    class Endereco {
        -rua: String
        -numero: int
        -bairro: String
        +Endereco(rua: String, numero: int, bairro: String)
        +getEnderecoCompleto(): String
    }
    class Mesa {
        -numero: int
        -ocupada: boolean
        -horaChegada: LocalDateTime
        +Mesa(numero: int)
        +ocupar(chegada: LocalDateTime): void
        +liberar(): void
        +isOcupada(): boolean
    }
    class Regiao {
        -nome: String
        -mesas: List~Mesa~
        -garcons: List~Garcom~
        +Regiao(nome: String)
        +adicionarMesa(mesa: Mesa): void
        +adicionarGarcom(garcom: Garcom): void
        +garcomAtendeMesa(garcom: Garcom, mesa: Mesa): boolean
    }

    %% ===== Pedidos e fechamento =====
    class Cliente {
        -id: int
        -nome: String
        -endereco: Endereco
        +Cliente(id: int, nome: String)
        +Cliente(id: int, nome: String, endereco: Endereco)
    }
    class ItemPedido {
        -item: ItemCardapio
        -devolvido: boolean
        -motivoDevolucao: String
        +ItemPedido(item: ItemCardapio)
        +registrarDevolucao(motivo: String): void
    }
    class Pedido {
        -id: int
        -cliente: Cliente
        -atendente: Funcionario
        -itens: List~ItemPedido~
        -mesa: Mesa
        -enderecoEntrega: Endereco
        -horaPedido: LocalDateTime
        -horaEntrega: LocalDateTime
        -dataHoraAgendada: LocalDateTime
        -pago: boolean
        +Pedido(id: int, cliente: Cliente, atendente: Funcionario)
        +adicionarItem(item: ItemCardapio): void
        +registrarEntrega(horaEntrega: LocalDateTime): void
        +isEntregue(): boolean
        +calcularTempoAtendimento(): long
        +calcularTotal(): double
        +exibirResumo(): void
        +isPago(): boolean
        +setPago(pago: boolean): void
    }
    class Nota {
        -pedidos: List~Pedido~
        -cliente: Cliente
        -valorTotal: double
        -tempoMedioAtendimento: double
        -tempoPermanencia: long
        +Nota(cliente: Cliente, pedidos: List~Pedido~)
        +calcularTotal(): double
        +calcularTempoMedioAtendimento(): double
        +calcularTempoPermanencia(): long
        +emitirNota(pagamento: FormaPagamento, gerente: Gerente, manobrista: Manobrista): boolean
    }

    %% ===== Relacionamentos de domínio =====
    Cliente "1" --> "0..1" Endereco : possui
    Cliente "1" -- "1..*" Pedido : faz >
    Pedido "*" -- "1" Funcionario : atendido por >
    Pedido "*" --> "0..1" Mesa : ocupa
    Pedido "*" --> "0..1" Endereco : entrega em
    Pedido "1" *-- "1..*" ItemPedido : compõe
    ItemPedido "*" --> "1" ItemCardapio : referencia

    Regiao "1" o-- "1..*" Mesa : agrupa
    Regiao "1" o-- "1..*" Garcom : aloca

    Entregador ..> Pedido : entrega
    Gerente ..> Manobrista : aciona
    Manobrista ..> Cliente : busca carro de

    Nota "1" -- "1..*" Pedido : consolida
    Nota "*" --> "1" Cliente : emitida para
    Nota ..> FormaPagamento : depende
    Nota ..> Gerente : notifica
    Nota ..> Manobrista : repassa

    %% ===== Interface e serviço =====
    Main ..> RestauranteService : usa
    AppFX ..> RestauranteService : usa
    RestauranteService "1" o-- "*" Pedido : gerencia
    RestauranteService "1" o-- "*" Cliente : cadastra
    RestauranteService "1" o-- "*" ItemCardapio : cardápio
    RestauranteService "1" o-- "1..*" Regiao : salão
    RestauranteService "1" --> "1" Telefonista : atendimento por telefone
    RestauranteService "1" --> "1" Gerente
    RestauranteService "1" --> "1" Manobrista
    RestauranteService "1" --> "1" Entregador
    RestauranteService ..> Nota : emite
    RestauranteService ..> FormaPagamento : cria
```
