package me.pintoadmin.cardTerminal.networking;

import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.golf.*;
import me.pintoadmin.cardTerminal.games.multiplayer.trash.*;

public class GolfServer extends GameServer<GolfProtocol.Message> {
    private final GolfEngine engine;

    private GolfLocal local;

    public GolfServer(int port, GolfEngine engine) {
        super("Golf Server", port, 4, GolfProtocol.Message.class);
        this.engine = engine;
        start();
    }

    @Override
    protected GolfProtocol.Message newMessage() {
        return new GolfProtocol.Message();
    }

    @Override
    protected GolfProtocol.Message createSnapshot(int player) {
        GolfProtocol.Message message = newMessage();
        synchronized (engine) {
            message.playerIndex = player;
            message.startingPlayer = engine.getStartingPlayer();
            message.players = engine.getPlayers();
            message.state = engine.getState().name();
            message.scores = engine.getScores();
            message.stocks = new ArrayList<>();
            for (Card[] stock : engine.getStocks()) {
                List<GameProtocol.CardData> list = new ArrayList<>();
                for (Card card : stock) {
                    list.add(card != null ? new GameProtocol.CardData(card) : null);
                }
                message.stocks.add(list.toArray(GameProtocol.CardData[]::new));
            }
            message.topDiscard =
                    engine.getTopDiscard() != null
                            ? new GameProtocol.CardData(engine.getTopDiscard())
                            : null;
            message.turn = engine.getCurrentPlayerTurn();
            message.deal = engine.getDeal();
        }
        return message;
    }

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

    @Override
    protected void onClientConnected(int player) {
        engine.addPlayer();
        updateClients();
        resizeClients();
    }

    @Override
    protected void handleMessage(
            GameServer<GolfProtocol.Message>.Client client, GolfProtocol.Message message) {
        if (message.type.equals("moveCard")) {
            moveCard(client, message);
        } else if (message.type.equals("drawCard")) {
            drawCard(client);
        } else if (message.type.equals("endTurn")) {
            endTurn(client);
        } else {
            sendError(client, "Unknown message type: " + message.type);
        }
    }

    private void moveCard(Client client, GolfProtocol.Message message) {
        int player = client.playerId();
        Card[] stock = engine.getStocks().get(player);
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

    private void endTurn(Client client) {
        int player = client.playerId();
        if (!engine.endTurn(player)) {
            sendError(client, "End turn not accepted");
        }
    }
}
