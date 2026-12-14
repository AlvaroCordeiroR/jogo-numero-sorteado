package pitiupi.numerosecreto.ui;

import pitiupi.application.messaging.MessageDispatcher;
import pitiupi.application.messaging.SendTarget;
import pitiupi.application.messaging.TransportMode;
import pitiupi.control.ConnectionManager;
import pitiupi.numerosecreto.game.GameController;
import pitiupi.numerosecreto.net.GameMessage;
import pitiupi.presentation.shell.LocalNetworkInfo;
import pitiupi.presentation.shell.PeerIpv4;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.net.InetAddress;

/** Interface para anfitrião e participante da partida individual. */
public class NumeroSecretoPanel extends JPanel {
    private final ConnectionManager connectionManager;
    private final GameController hostGame = new GameController();
    private final JTextField peerIpField = new JTextField(14);
    private final JTextField guessField = new JTextField(5);
    private final JButton startButton = new JButton("Criar partida");
    private final JButton guessButton = new JButton("Enviar tentativa");
    private final JLabel status = new JLabel("Informe o IP do outro jogador para começar.");
    private final JTextArea history = new JTextArea(12, 48);
    private String currentGuestGameId;
    private String currentHostIp;
    private boolean guestGameActive;

    public NumeroSecretoPanel(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("IP do outro jogador:"));
        top.add(peerIpField);
        top.add(startButton);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(new JLabel("Seu palpite (1 a 100):"));
        bottom.add(guessField);
        bottom.add(guessButton);
        guessButton.setEnabled(false);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(history), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.NORTH);
        footer.add(bottom, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        startButton.addActionListener(e -> startGame());
        guessButton.addActionListener(e -> sendGuess());
        append("Desafio do Número Secreto — escolha um papel: quem cria a partida será o anfitrião; quem recebe poderá tentar adivinhar.");
    }

    public void setPeerAddress(String address) {
        if (address != null && !address.isBlank()) peerIpField.setText(PeerIpv4.normalize(address));
    }

    private InetAddress selectedPeer() throws Exception {
        String ip = PeerIpv4.normalize(peerIpField.getText());
        if (ip.isBlank()) throw new IllegalArgumentException("Informe o IP do outro jogador.");
        return InetAddress.getByName(ip);
    }

    private void startGame() {
        try {
            InetAddress peer = selectedPeer();
            String gameId = hostGame.startGame();
            String localIp = LocalNetworkInfo.bestLocalIpv4();
            GameMessage message = GameMessage.start(gameId, connectionManager.getUserName(), localIp);
            int sent = MessageDispatcher.send(connectionManager, message,
                    SendTarget.singlePeer(peer), TransportMode.TCP);
            if (sent == 0) {
                hostGame.endGame();
                status.setText("Não foi possível enviar. Confira IP, porta e conexão.");
                return;
            }
            append("Partida criada para " + peer.getHostAddress() + ". Número secreto escolhido (não enviado ao participante).");
            status.setText("Aguardando as tentativas do participante…");
            startButton.setEnabled(false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Não foi possível criar a partida", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void sendGuess() {
        try {
            int guess = Integer.parseInt(guessField.getText().trim());
            if (guess < 1 || guess > 100) throw new NumberFormatException();
            InetAddress host = InetAddress.getByName(currentHostIp);
            GameMessage message = GameMessage.guess(currentGuestGameId,
                    connectionManager.getUserName(), LocalNetworkInfo.bestLocalIpv4(), guess);
            int sent = MessageDispatcher.send(connectionManager, message,
                    SendTarget.singlePeer(host), TransportMode.TCP);
            if (sent == 0) {
                status.setText("Não foi possível enviar a tentativa. Verifique a conexão.");
                return;
            }
            append("Você tentou: " + guess);
            guessField.setText("");
            guessButton.setEnabled(false);
            status.setText("Aguardando resposta do anfitrião…");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Digite um número inteiro entre 1 e 100.", "Palpite inválido", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            status.setText("IP do anfitrião inválido: " + ex.getMessage());
        }
    }

    public void receive(GameMessage message) {
        if (!GameMessage.VERSION.equals(message.getProtocolVersion())) {
            append("Mensagem ignorada: versão de protocolo incompatível.");
            return;
        }
        switch (message.getType() == null ? "" : message.getType()) {
            case GameMessage.GAME_START -> {
                currentGuestGameId = message.getGameId();
                currentHostIp = PeerIpv4.normalize(message.getSenderIp());
                guestGameActive = true;
                guessButton.setEnabled(true);
                startButton.setEnabled(true);
                append("Partida recebida de " + message.getPlayerName() + ". Adivinhe o número entre 1 e 100.");
                status.setText("Partida ativa. Digite seu palpite.");
            }
            case GameMessage.GUESS -> receiveGuess(message);
            case GameMessage.GUESS_RESULT -> receiveResult(message);
            default -> append("Mensagem SNP desconhecida ignorada.");
        }
    }

    private void receiveGuess(GameMessage message) {
        if (message.getSenderIp() == null || message.getSenderIp().isBlank()) {
            append("Palpite ignorado: endereço do participante ausente.");
            return;
        }
        GameController.GuessOutcome outcome = hostGame.checkGuess(message.getGameId(), message.getGuess());
        try {
            InetAddress guest = InetAddress.getByName(PeerIpv4.normalize(message.getSenderIp()));
            GameMessage response = GameMessage.result(message.getGameId(), outcome.result(),
                    outcome.attempts(), outcome.result().equals(GameMessage.RESULT_CORRECT)
                            ? "Parabéns! Você acertou." : outcome.result().equals(GameMessage.RESULT_HIGHER)
                            ? "O número secreto é maior." : outcome.result().equals(GameMessage.RESULT_LOWER)
                            ? "O número secreto é menor." : "Tentativa inválida ou partida encerrada.");
            MessageDispatcher.send(connectionManager, response, SendTarget.singlePeer(guest), TransportMode.TCP);
            append("" + message.getPlayerName() + " tentou " + message.getGuess() + ". " + response.getDetail());
            if (GameMessage.RESULT_CORRECT.equals(outcome.result())) {
                status.setText("Partida encerrada. Número secreto: " + hostGame.getSecretNumber());
                startButton.setEnabled(true);
            }
        } catch (Exception ex) {
            append("Não foi possível responder ao participante: " + ex.getMessage());
        }
    }

    private void receiveResult(GameMessage message) {
        if (!guestGameActive || currentGuestGameId == null
                || !currentGuestGameId.equals(message.getGameId())) return;
        append("Resposta: " + message.getDetail() + " (tentativa " + message.getAttempts() + ")");
        if (GameMessage.RESULT_CORRECT.equals(message.getResult())) {
            guestGameActive = false;
            guessButton.setEnabled(false);
            status.setText("Você venceu! Número descoberto em " + message.getAttempts() + " tentativa(s).");
        } else if (GameMessage.RESULT_INVALID.equals(message.getResult())) {
            guessButton.setEnabled(false);
            status.setText(message.getDetail());
        } else {
            guessButton.setEnabled(true);
            status.setText("Faça outra tentativa.");
        }
    }

    private void append(String text) {
        history.append(text + "\n");
        history.setCaretPosition(history.getDocument().getLength());
    }
}
