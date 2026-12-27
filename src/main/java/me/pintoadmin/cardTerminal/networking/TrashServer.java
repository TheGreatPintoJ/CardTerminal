package me.pintoadmin.cardTerminal.networking;

import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.games.multiplayer.trash.*;

public class TrashServer extends GameServer<TrashProtocol.Message> {
    private final TrashEngine engine;

    private TrashLocal local;

    public TrashServer(int port, TrashEngine engine) {
        super("Trash Server", port, 4, TrashProtocol.Message.class);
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

    public void showScoresClients() {
        if (local != null) local.holdScores();
        broadcastEvent("showScores");
    }

    public void endGameClients() {
        if (local != null) local.endGame();
        broadcastEvent("endGame");
    }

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
            message.startingPlayer = engine.getStartingPlayer();
            message.players = engine.getPlayers();
            message.state = engine.getState().name();
            message.progress = engine.getProgress();
            message.stocks = new ArrayList<>();
            for (Card[] stock : engine.getStocks()) {
                List<GameProtocol.CardData> list = new ArrayList<>();
                for (Card card : stock) {
                    list.add(card != null ? new GameProtocol.CardData(card) : null);
                }
                message.stocks.add(list.toArray(GameProtocol.CardData[]::new));
            }
            message.holdingCard =
                    engine.getHoldingCard() != null
                            ? new GameProtocol.CardData(engine.getHoldingCard())
                            : null;
            message.turn = engine.getCurrentPlayerTurn();
        }
        return message;
    }

    @Override
    protected void handleMessage(Client client, TrashProtocol.Message message) {
        if (message.type.equals("moveCard")) {
            moveCard(client, message);
        } else if (message.type.equals("drawCard")) {
            drawCard(client);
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

    private void drawCard(Client client) {
        int player = client.playerId();
        if (!engine.drawCard(player)) {
            sendError(client, "Draw was not accepted");
        }
    }
}
