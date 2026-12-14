package pitiupi.numerosecreto.plugin;

import pitiupi.api.plugin.PeerActionsRegistrar;
import pitiupi.api.plugin.PluginWorkspace;
import pitiupi.application.peeractions.PeerAction;
import pitiupi.application.peeractions.PeerActionTarget;
import pitiupi.application.peeractions.PeerTarget;
import pitiupi.control.ConnectionManager;
import pitiupi.models.Messages.Message;
import pitiupi.models.Plugin;
import pitiupi.numerosecreto.net.GameMessage;
import pitiupi.numerosecreto.ui.NumeroSecretoPanel;

import javax.swing.SwingUtilities;
import java.util.List;

public class NumeroSecretoPlugin extends Plugin {
    private NumeroSecretoPanel panel;
    private PluginWorkspace workspace;
    private ConnectionManager connectionManager;

    @Override
    public void createPlugin(ConnectionManager connectionManager, PluginWorkspace workspace) {
        this.connectionManager = connectionManager;
        this.workspace = workspace;
        this.panel = new NumeroSecretoPanel(connectionManager);
        bindShellWorkspaceContent(panel);
        installPeerActions(workspace.peerActions());
    }

    @Override
    public void installPeerActions(PeerActionsRegistrar registrar) {
        registrar.register(PeerAction.of(
                "numero-secreto.peer",
                "Jogar Número Secreto com esta pessoa",
                PeerActionTarget.SINGLE_PEER,
                target -> {
                    if (target instanceof PeerTarget.Single single) {
                        single.peer().getInetAddress().ifPresent(address -> {
                            panel.setPeerAddress(address.getHostAddress());
                            workspace.openOrFocusTab(getIdentifier(), getDisplayName());
                        });
                    }
                }
        ));
    }

    @Override
    public List<Class<? extends Message>> getMessages() {
        return List.of(GameMessage.class);
    }

    @Override
    public void receiveMessage(Message message) {
        if (message instanceof GameMessage gameMessage && panel != null) {
            SwingUtilities.invokeLater(() -> panel.receive(gameMessage));
        }
    }

    @Override public String getName() { return "Número Secreto"; }
    @Override public String getDisplayName() { return "Desafio do Número Secreto"; }
    @Override public String getAuthor() { return "Plugin acadêmico"; }
    @Override public String getVersion() { return "1.0"; }
    @Override public String getIdentifier() { return "pitiupi.numero-secreto"; }
}
