package pitiupi.numerosecreto.net;

import pitiupi.models.Messages.Message;

/** Mensagem do protocolo SNP (Secret Number Protocol), versão 1.0. */
public class GameMessage extends Message {
    public static final String VERSION = "SNP/1.0";
    public static final String GAME_START = "GAME_START";
    public static final String GUESS = "GUESS";
    public static final String GUESS_RESULT = "GUESS_RESULT";

    public static final String RESULT_HIGHER = "HIGHER";
    public static final String RESULT_LOWER = "LOWER";
    public static final String RESULT_CORRECT = "CORRECT";
    public static final String RESULT_INVALID = "INVALID";

    private String protocolVersion;
    private String type;
    private String gameId;
    private String playerName;
    private String senderIp;
    private int guess;
    private int attempts;
    private String result;
    private String detail;

    /** Construtor sem argumentos exigido pela desserialização do Pitiupi. */
    public GameMessage() {
        this.protocolVersion = VERSION;
    }

    public static GameMessage start(String gameId, String playerName, String senderIp) {
        GameMessage message = new GameMessage();
        message.type = GAME_START;
        message.gameId = gameId;
        message.playerName = playerName;
        message.senderIp = senderIp;
        return message;
    }

    public static GameMessage guess(String gameId, String playerName, String senderIp, int guess) {
        GameMessage message = new GameMessage();
        message.type = GUESS;
        message.gameId = gameId;
        message.playerName = playerName;
        message.senderIp = senderIp;
        message.guess = guess;
        return message;
    }

    public static GameMessage result(String gameId, String result, int attempts, String detail) {
        GameMessage message = new GameMessage();
        message.type = GUESS_RESULT;
        message.gameId = gameId;
        message.result = result;
        message.attempts = attempts;
        message.detail = detail;
        return message;
    }

    public String getProtocolVersion() { return protocolVersion; }
    public String getType() { return type; }
    public String getGameId() { return gameId; }
    public String getPlayerName() { return playerName; }
    public String getSenderIp() { return senderIp; }
    public int getGuess() { return guess; }
    public int getAttempts() { return attempts; }
    public String getResult() { return result; }
    public String getDetail() { return detail; }
}
