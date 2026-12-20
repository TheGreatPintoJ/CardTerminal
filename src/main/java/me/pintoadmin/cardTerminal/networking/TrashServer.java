package me.pintoadmin.cardTerminal.networking;

import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.games.multiplayer.trash.*;

public class TrashServer extends GameServer<TrashProtocol.Message> {
    private final TrashEngine engine;

    private TrashLocal local;

    public TrashServer(int port, TrashEngine engine) {
        super("Trash", port, 4, TrashProtocol.Message.class);
        this.engine = engine;
        start();
    }

    public void addLocalClient(TrashLocal local) {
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

    //    public void showScoresClients() {
    //        if (local != null) local.holdScores();
    //        broadcastEvent("showScores");
    //    }
    //
    //    public void endGameClients() {
    //        if (local != null) local.endGame();
    //        broadcastEvent("endGame");
    //    }

    @Override
    protected TrashProtocol.Message newMessage() {
        return new TrashProtocol.Message();
    }

    @Override
    protected void onClientConnected(int player) {
        engine.addPlayer();
        updateClients();
        resizeClients();
    }

    @Override
    protected TrashProtocol.Message createSnapshot(int player) {
        TrashProtocol.Message message = new TrashProtocol.Message();
        synchronized (engine) {
            message.playerIndex = player;
            message.currentPlayer = engine.getCurrentPlayerTurn();
            message.startingPlayer = engine.getStartingPlayer();
            message.players = engine.getPlayers();
            message.gameState = engine.getState().name();
            message.scores = new int[4];
        }
        return message;
    }

    @Override
    protected void handleMessage(Client client, TrashProtocol.Message message) {
        if (message.type.equals("moveCard")) {
            moveCard(client, message);
        } else {
            sendError(client, "Unknown message type: " + message.type);
        }
    }

    private void moveCard(Client client, TrashProtocol.Message message) {
        int player = client.playerId();
        Card[] stock = engine.getStock(player);
        if (message.cardIndex == null
                || message.cardIndex < 0
                || message.cardIndex >= stock.length) {
            sendError(client, "Card index is out of range");
            return;
        }
        if (!engine.moveCard(player, message.cardIndex)) {
            sendError(client, "Card play was not accepted");
        }
    }
}
