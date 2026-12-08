package me.pintoadmin.cardTerminal.networking;

import java.util.ArrayList;
import java.util.List;
import me.pintoadmin.cardTerminal.Card;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.HeartsEngine;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.HeartsLocal;

public class HeartsServer extends GameServer<HeartsProtocol.Message> {
    private final HeartsEngine engine;

    private HeartsLocal local;

    public HeartsServer(int port, HeartsEngine engine) {
        super("Hearts", port, 4, HeartsProtocol.Message.class);
        this.engine = engine;
        start();
    }

    public void addLocalClient(HeartsLocal local) {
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
    protected HeartsProtocol.Message newMessage() {
        return new HeartsProtocol.Message();
    }

    @Override
    protected void onClientConnected(int player) {
        updateClients();
        resizeClients();
    }

    @Override
    protected HeartsProtocol.Message createSnapshot(int player) {
        HeartsProtocol.Message message = new HeartsProtocol.Message();
        synchronized (engine) {
            message.playerIndex = player;
            message.hand =
                    engine.getCards(player).stream().map(HeartsProtocol.CardData::new).toList();
            message.playedCards =
                    engine.getPlayedCards().stream().map(HeartsProtocol.CardData::new).toList();
            message.currentPlayer = engine.getCurrentPlayerTurn();
            message.startingPlayer = engine.getStartingPlayer();
            message.remotePlayers = engine.getRemotePlayers();
            message.gameState = engine.getState().name();
            message.scores = new int[4];
            message.cardCounts = new int[4];
            for (int i = 0; i < 4; i++) {
                message.scores[i] = engine.getScores().get(i);
                message.cardCounts[i] = engine.getNumCards(i);
            }
            message.heartsBroken = engine.isHeartsBroken();
            message.activeSuit =
                    engine.getActiveSuit() == null ? null : engine.getActiveSuit().name();
            message.deal = engine.getDeal();
            message.trick = engine.getTrick();
            for (int i = 0; i < 4; i++) {
                message.wonTricks.put(
                        i,
                        engine.getWonTricks().get(i).stream()
                                .map(HeartsProtocol.CardData::new)
                                .toList());
            }
        }
        return message;
    }

    @Override
    protected void handleMessage(Client client, HeartsProtocol.Message message) {
        switch (message.type) {
            case "playCard" -> playCard(client, message);
            case "passCards" -> passCards(client, message);
            default -> sendError(client, "Unknown message type: " + message.type);
        }
    }

    private void playCard(Client client, HeartsProtocol.Message message) {
        int player = client.playerId();
        List<Card> hand = engine.getCards(player);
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

    private void passCards(Client client, HeartsProtocol.Message message) {
        int player = client.playerId();
        if (message.cardIndices == null || message.cardIndices.length != 3) {
            sendError(client, "Passing requires exactly three card indices");
            return;
        }
        List<Card> hand = engine.getCards(player);
        List<Card> cards = new ArrayList<>();
        for (int index : message.cardIndices) {
            if (index < 0 || index >= hand.size()) {
                sendError(client, "Card index is out of range");
                return;
            }
            cards.add(hand.get(index));
        }
        if (cards.stream().distinct().count() != 3) {
            sendError(client, "Passed card indices must be distinct");
            return;
        }
        if (!engine.passCards(player, cards.toArray(Card[]::new))) {
            sendError(client, "Card pass was not accepted");
        }
    }
}
