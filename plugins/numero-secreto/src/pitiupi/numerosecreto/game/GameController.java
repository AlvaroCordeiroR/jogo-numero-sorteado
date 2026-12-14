package pitiupi.numerosecreto.game;

import java.util.UUID;

/** Regras da partida. O número secreto existe somente no lado anfitrião. */
public class GameController {
    public record GuessOutcome(String result, int attempts, boolean finished) { }

    private String gameId;
    private int secretNumber;
    private int attempts;
    private boolean active;

    public String startGame() {
        gameId = UUID.randomUUID().toString();
        secretNumber = 1 + (int) (Math.random() * 100);
        attempts = 0;
        active = true;
        return gameId;
    }

    public GuessOutcome checkGuess(String receivedGameId, int guess) {
        if (!active || gameId == null || !gameId.equals(receivedGameId)) {
            return new GuessOutcome("INVALID", attempts, true);
        }
        if (guess < 1 || guess > 100) {
            return new GuessOutcome("INVALID", attempts, false);
        }
        attempts++;
        if (guess < secretNumber) {
            return new GuessOutcome("HIGHER", attempts, false);
        }
        if (guess > secretNumber) {
            return new GuessOutcome("LOWER", attempts, false);
        }
        active = false;
        return new GuessOutcome("CORRECT", attempts, true);
    }

    public boolean isActive() { return active; }
    public int getSecretNumber() { return secretNumber; }
    public int getAttempts() { return attempts; }
    public String getGameId() { return gameId; }
    public void endGame() { active = false; }
}
