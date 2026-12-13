package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import com.googlecode.lanterna.input.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.networking.*;

public class UnoRemote extends UnoLocal {
    private final String host;
    private final int port;
    private final GameClient<UnoProtocol.Message> client;

    public UnoRemote(String host, int port) {
        super(true);
        this.host = host;
        this.port = port;
        client =
                new GameClient<>("Uno", host, port, UnoProtocol.Message.class, this::handleMessage);
    }

    public UnoRemote(String host, int port, long seed, int endingPoints) {
        this(host, port);
    }

    @Override
    public boolean isRemoteGame() {
        return true;
    }

    @Override
    protected void submitPlayCard(UnoCard card) {
        UnoProtocol.Message message = new UnoProtocol.Message("playCard");
        message.cardIndex = ourCards.indexOf(card);
        client.send(message);
    }

    @Override
    protected void submitDrawCard() {
        UnoProtocol.Message message = new UnoProtocol.Message("drawCard");
        client.send(message);
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        Action result = super.handleInput(keyStroke);
        if (result == Action.BACK_TO_MENU) client.close();
        return result;
    }

    @Override
    public Game newGame() {
        return new UnoRemote(host, port);
    }

    @Override
    public Game restart() {
        return new UnoRemote(host, port);
    }

    private void handleMessage(UnoProtocol.Message message) {
        if (GameProtocol.TYPE_GAME_STATE.equals(message.type)) {
            applySnapshot(message);
        } else if ("resizeScreen".equals(message.type)) {
            resize();
        } else if ("showScores".equals(message.type)) {
            endRound();
        } else if ("endGame".equals(message.type)) {
            endGame();
        } else {
            System.err.println("Unknown Hearts server message type: " + message.type);
        }
    }

    private void applySnapshot(UnoProtocol.Message message) {
        try {
            if (message.playerIndex < 0
                    || message.playerIndex > 3
                    || message.hand == null
                    || message.currentPlayer < 0
                    || message.currentPlayer > 3
                    || message.remotePlayers.length != 4
                    || message.state == null
                    || message.cardAmounts.length != 4
                    || message.startingPlayer < 0
                    || message.startingPlayer > 3
                    || message.wonDeals.length != 4
                    || message.calling.length != 4) {
                throw new IllegalArgumentException("Invalid game-state fields");
            }

            localPlayer = message.playerIndex;
            ourCards = decodeCards(message.hand);
            topDiscard = message.topDiscard == null ? null : message.topDiscard.toCard();
            currentPlayerTurn = message.currentPlayer;
            remotePlayers = message.remotePlayers;
            state = UnoEngine.GameState.valueOf(message.state);
            cardAmounts = message.cardAmounts;
            startingPlayer = message.startingPlayer;
            waitingForWild = message.waitingForWild;
            wonDeals = message.wonDeals;
            calling = message.calling;

            handleUpdate();
            resize();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Received invalid game state from Hearts server: " + e.getMessage());
        }
    }

    private List<UnoCard> decodeCards(List<UnoProtocol.CardData> cards) {
        List<UnoCard> decoded = new ArrayList<>();
        for (UnoProtocol.CardData card : cards) {
            if (card == null) throw new IllegalArgumentException("Card data must not be null");
            decoded.add(card.toCard());
        }
        return decoded;
    }
}
