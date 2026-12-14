# Especificação do protocolo SNP/1.0

**Nome:** Secret Number Protocol  
**Versão:** 1.0  
**Escopo:** comunicação individual entre dois peers Pitiupi  
**Transporte:** TCP unicast via `MessageDispatcher`  
**Codificação:** serialização de objetos Java (`GameMessage extends Message`)

## 1. Papéis

- **Anfitrião:** inicia a partida, sorteia e mantém o número secreto, valida palpites e envia resultados.
- **Participante:** recebe o início, envia palpites e apresenta as dicas recebidas.

## 2. Envelope

O objeto `GameMessage` possui os campos `protocolVersion`, `type`, `gameId`, `playerName`, `senderIp`, `guess`, `attempts`, `result` e `detail`. O construtor sem argumentos existe para a desserialização Java do Pitiupi.

## 3. Mensagens

| Tipo | Origem → destino | Campos utilizados |
|---|---|---|
| `GAME_START` | Anfitrião → Participante | `protocolVersion`, `type`, `gameId`, `playerName`, `senderIp` |
| `GUESS` | Participante → Anfitrião | `protocolVersion`, `type`, `gameId`, `playerName`, `senderIp`, `guess` |
| `GUESS_RESULT` | Anfitrião → Participante | `protocolVersion`, `type`, `gameId`, `attempts`, `result`, `detail` |

## 4. Códigos de resultado

- `HIGHER`: segredo maior que o palpite.
- `LOWER`: segredo menor que o palpite.
- `CORRECT`: palpite correto e encerramento da partida.
- `INVALID`: palpite inválido ou partida não reconhecida/encerrada.

## 5. Regras operacionais

1. O anfitrião gera um UUID para `gameId` e um inteiro aleatório de 1 a 100.
2. O número secreto não é incluído em nenhuma mensagem.
3. O participante só envia palpites inteiros no intervalo permitido.
4. O anfitrião valida `gameId`, intervalo e estado da partida.
5. O anfitrião incrementa `attempts` para cada palpite válido.
6. A partida termina após `CORRECT`.
7. Mensagens com versão incompatível são ignoradas.
