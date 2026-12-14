# Especificação do protocolo SNP/1.0

**Nome:** Secret Number Protocol  
**Versão:** 1.0  
**Escopo:** comunicação individual entre dois peers Pitiupi  
**Transporte:** TCP unicast via `MessageDispatcher`  
**Codificação:** serialização de objetos Java (`GameMessage extends Message`)

## 1. Papéis

- **Anfitrião:** inicia a partida, sorteia e mantém o número secreto, valida palpites e envia resultados.
- **Participante:** recebe o início da partida, envia palpites e apresenta as dicas recebidas.

## 2. Estrutura das mensagens

O objeto `GameMessage` possui os seguintes campos:

| Campo             | Tipo      | Descrição |
| `protocolVersion` | String    | Versão do protocolo |
| `type`            | String    | Tipo da mensagem |
| `gameId`          | String    | Identificador único da partida |
| `playerName`      | String    | Nome do jogador |
| `senderIp`        | String    | Endereço IP do remetente |
| `guess`           | int       | Número escolhido pelo participante |
| `attempts`        | int       | Quantidade de tentativas válidas |
| `result`          | String    | Resultado do palpite |
| `detail`          | String    | Informação adicional para a interface |

## 3. Tipos de mensagem

### GAME_START
Enviada pelo anfitrião ao participante quando uma partida é criada. Contém a identificação da partida e os dados necessários para a comunicação.

### GUESS
Enviada pelo participante ao anfitrião a cada tentativa. Contém o número escolhido, que deve estar entre 1 e 100.

### GUESS_RESULT
Enviada pelo anfitrião como resposta ao palpite. Informa se o número secreto é maior, menor ou igual ao número escolhido.

## 4. Códigos de resultado

- `HIGHER`: o número secreto é maior que o palpite.
- `LOWER`: o número secreto é menor que o palpite.
- `CORRECT`: o participante acertou o número secreto.
- `INVALID`: o palpite é inválido ou a partida não foi reconhecida.

## 5. Regras da comunicação

1. O anfitrião gera um identificador UUID para a partida.
2. O anfitrião sorteia um número inteiro entre 1 e 100.
3. O número secreto permanece armazenado no anfitrião e não é transmitido.
4. O participante envia seus palpites ao anfitrião.
5. O anfitrião valida o identificador da partida e o intervalo do palpite.
6. Cada palpite válido incrementa o contador de tentativas.
7. A partida termina quando o participante acerta o número.
8. Mensagens com versões incompatíveis do protocolo são ignoradas.

## 6. Sequência de comunicação

Anfitrião → Participante: `GAME_START`  
Participante → Anfitrião: `GUESS`  
Anfitrião → Participante: `GUESS_RESULT`

A troca de mensagens `GUESS` e `GUESS_RESULT` continua até o participante acertar o número secreto.