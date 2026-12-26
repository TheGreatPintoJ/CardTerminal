package me.pintoadmin.cardTerminal.networking;

import me.pintoadmin.cardTerminal.games.multiplayer.golf.*;
import me.pintoadmin.cardTerminal.games.multiplayer.trash.*;

public class GolfServer extends GameServer<GolfProtocol.Message> {
    private final GolfEngine engine;

    private GolfLocal local;

    public GolfServer(int port, GolfEngine engine) {
        super("Golf Server", port, 4, GolfProtocol.Message.class);
        this.engine = engine;
    }

    @Override
    protected GolfProtocol.Message newMessage() {
        return null;
    }

    @Override
    protected GolfProtocol.Message createSnapshot(int player) {
        return null;
    }

    @Override
    protected void handleMessage(
            GameServer<GolfProtocol.Message>.Client client, GolfProtocol.Message message) {}

    public void addLocalClient(GolfLocal local) {
        this.local = local;
    }

    public void updateClients() {
        if (local != null) local.updateLocals();
        broadcastSnapshots();
    }

    public void resizeClients() {
        if (local != null) local.resize();
        broadcastEvent("resizeScreen");
    }

    public void showScoresClients() {
        if (local != null) local.holdScores();
        broadcastEvent("showScores");
    }

    public void endGameClients() {
        if (local != null) local.endGame();
        broadcastEvent("endGame");
    }
}
