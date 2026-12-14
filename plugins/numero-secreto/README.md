# Desafio do Número Secreto

Plugin individual para o Pitiupi. Um usuário cria uma partida e escolhe, de forma aleatória, um número secreto entre 1 e 100. O outro usuário recebe o início da partida e envia palpites. O anfitrião responde se o número secreto é maior, menor ou se foi acertado.

## Requisitos

- Java 17 ou superior (o núcleo deste repositório é compilado com Java 17).
- Apache Ant.
- Dois usuários/instâncias do Pitiupi na mesma rede e usando a mesma porta de sessão.

## Compilar

Na raiz do repositório:

```bash
cd pitiupi
ant jar
cd ..
ant -f plugins/numero-secreto/build.xml clean jar
```

O JAR será criado em `plugins/numero-secreto/dist/pitiupi.numero-secreto.jar`.

Para compilar e iniciar o catálogo completo:

```bash
./scripts/pitiupi.sh run --all
```

No Windows, use `scripts\\pitiupi.cmd run --all` conforme o README da raiz.

## Como jogar

1. Os dois usuários iniciam o Pitiupi, entram com nomes diferentes e usam a mesma porta.
2. Ambos abrem a aba **Plugins** e selecionam **Desafio do Número Secreto**.
3. O anfitrião informa o IPv4 do participante e clica em **Criar partida**.
4. O participante recebe o aviso de partida e digita palpites de 1 a 100.
5. O anfitrião recebe cada palpite e responde com uma dica: maior, menor ou correto.
6. A partida termina quando o participante acerta.

Também é possível abrir o plugin pelo menu contextual de uma pessoa na lista lateral: **Jogar Número Secreto com esta pessoa**. Essa ação preenche o IP do outro jogador.

## Protocolo SNP/1.0 — Secret Number Protocol

O plugin utiliza mensagens Java serializadas do Pitiupi, enviadas por `MessageDispatcher` com `TransportMode.TCP` e `SendTarget.singlePeer(...)`. O transporte é TCP unicast: uma conexão direcionada ao IPv4 do outro participante, usando a porta de sessão configurada no Pitiupi. O plugin não cria sockets próprios.

### Estrutura lógica comum

Todas as mensagens são instâncias de `GameMessage` e contêm:

| Campo | Tipo | Uso |
|---|---|---|
| `protocolVersion` | `String` | Versão do protocolo (`SNP/1.0`) |
| `type` | `String` | Tipo: `GAME_START`, `GUESS` ou `GUESS_RESULT` |
| `gameId` | `String` | UUID que identifica a partida |
| `playerName` | `String` | Nome do jogador que iniciou/enviou palpite |
| `senderIp` | `String` | IPv4 para o destinatário responder diretamente |
| `guess` | `int` | Palpite do participante (1–100) |
| `attempts` | `int` | Número de tentativas contabilizadas pelo anfitrião |
| `result` | `String` | Resultado: `HIGHER`, `LOWER`, `CORRECT` ou `INVALID` |
| `detail` | `String` | Texto explicativo para a interface |

Campos não aplicáveis a um tipo de mensagem permanecem vazios ou com valor padrão. O número secreto **nunca é enviado** em `GAME_START` ou nas respostas intermediárias.

### Tipos de mensagem

#### `GAME_START` — anfitrião → participante

Enviada quando o anfitrião cria uma partida. Contém `protocolVersion`, `type`, `gameId`, `playerName` e `senderIp`. O anfitrião gera o número secreto localmente e mantém o estado da partida.

#### `GUESS` — participante → anfitrião

Enviada para cada palpite. Contém `protocolVersion`, `type`, `gameId`, `playerName`, `senderIp` e `guess`. O valor deve ser um inteiro entre 1 e 100.

#### `GUESS_RESULT` — anfitrião → participante

Resposta a cada palpite. Contém `protocolVersion`, `type`, `gameId`, `attempts`, `result` e `detail`.

| `result` | Significado |
|---|---|
| `HIGHER` | O número secreto é maior que o palpite |
| `LOWER` | O número secreto é menor que o palpite |
| `CORRECT` | O palpite está correto; a partida termina |
| `INVALID` | Palpite fora do intervalo, partida inexistente ou encerrada |

### Sequência de comunicação

```text
Anfitrião                         Participante
    |                                  |
    |---------- GAME_START ----------->|
    |                                  |
    |<------------- GUESS -------------|
    |                                  |
    |---------- GUESS_RESULT --------->|
    |                                  |
    |<------------- GUESS -------------|
    |                                  |
    |---------- GUESS_RESULT --------->|
    |                                  |
    |       (CORRECT encerra jogo)     |
```

### Regras e validação

- O anfitrião é a autoridade da partida: sorteia e guarda o número secreto; o participante não o recebe.
- O intervalo permitido é de 1 a 100, inclusive.
- Tentativas válidas incrementam o contador no anfitrião.
- `gameId` impede que palpites de outra partida sejam tratados como parte da partida atual.
- O receptor verifica `protocolVersion` e ignora versões diferentes.
- O transporte TCP fornece entrega confiável e ordenada enquanto a conexão permanece ativa; falhas de conexão devem ser tratadas pelo usuário verificando IP, porta e disponibilidade do peer.
- O plugin declara `GameMessage.class` em `getMessages()`, permitindo que o núcleo desserialize e encaminhe a mensagem para `receiveMessage`.

## Limitações conhecidas da versão 1.0

- Uma partida ativa por instância do plugin.
- Não há cronômetro, ranking, persistência ou retomada de partida após desconexão.
- A descoberta de participantes e a presença são responsabilidade do núcleo Pitiupi.
