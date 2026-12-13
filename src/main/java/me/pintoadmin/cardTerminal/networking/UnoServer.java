package me.pintoadmin.cardTerminal.networking;

import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;

public class UnoServer extends GameServer<UnoProtocol.Message> {
    private final UnoEngine engine;

    private UnoLocal local;

    public UnoServer(int port, UnoEngine engine) {
        super("Uno", port, 4, UnoProtocol.Message.class);
        this.engine = engine;
        start();
    }

    public void addLocalClient(UnoLocal local) {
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

    public void endRoundClients() {
        if (local != null) local.endRound();
        broadcastEvent("endRound");
    }

    public void endGameClients() {
        if (local != null) local.endGame();
        broadcastEvent("endGame");
    }

    @Override
    protected UnoProtocol.Message newMessage() {
        return new UnoProtocol.Message();
    }

    @Override
    protected UnoProtocol.Message createSnapshot(int player) {
        UnoProtocol.Message message = new UnoProtocol.Message();
        synchronized (engine) {
            message.playerIndex = player;
            message.hand = engine.getCards(player).stream().map(UnoProtocol.CardData::new).toList();
            message.topDiscard =
                    engine.getTopDiscard() == null
                            ? null
                            : new UnoProtocol.CardData(engine.getTopDiscard());
            message.currentPlayer = engine.getCurrentPlayerTurn();
            message.remotePlayers = engine.getRemotePlayers();
            message.state = engine.getState().name();
            message.cardAmounts = engine.getCardAmounts();
            message.startingPlayer = engine.getStartingPlayer();
            message.waitingForWild = engine.isWaitingForWild();
            message.wonDeals = engine.getWonDeals();
            message.calling = engine.getCalling();
        }
        return message;
    }

    @Override
    protected void handleMessage(
            GameServer<UnoProtocol.Message>.Client client, UnoProtocol.Message message) {
        switch (message.type) {
            case "playCard" -> playCard(client, message);
            case "drawCard" -> engine.drawCard(client.playerId());
            default -> sendError(client, "Unknown message type: " + message.type);
        }
    }

    private void playCard(Client client, UnoProtocol.Message message) {
        int player = client.playerId();
        List<UnoCard> hand = engine.getCards(player);
        if (message.cardIndex == null
                || message.cardIndex < 0
                || message.cardIndex >= hand.size()) {
            sendError(client, "Card index is out of range");
            return;
        }
        if (!engine.playCard(player, hand.get(message.cardIndex))) {
            sendError(client, "Card play was not accepted");
        }
    }
}
