package me.pintoadmin.cardTerminal.games.multiplayer.hearts;

import com.googlecode.lanterna.input.KeyStroke;
import java.util.*;
import me.pintoadmin.cardTerminal.Card;
import me.pintoadmin.cardTerminal.Game;
import me.pintoadmin.cardTerminal.networking.GameClient;
import me.pintoadmin.cardTerminal.networking.GameProtocol;
import me.pintoadmin.cardTerminal.networking.HeartsProtocol;

public class HeartsRemote extends HeartsLocal {
    private final String host;
    private final int port;
    private final GameClient<HeartsProtocol.Message> client;

    public HeartsRemote(String host, int port) {
        super(true);
        this.host = host;
        this.port = port;
        client =
                new GameClient<>(
                        "Hearts", host, port, HeartsProtocol.Message.class, this::handleMessage);
    }

    public HeartsRemote(String host, int port, long seed, int endingPoints) {
        this(host, port);
    }

    @Override
    protected boolean isRemoteGame() {
        return true;
    }

    @Override
    protected void submitPlayCard(int player, Card card) {
        HeartsProtocol.Message message = new HeartsProtocol.Message("playCard");
        message.cardIndex = ourCards.indexOf(card);
        client.send(message);
    }

    @Override
    protected void submitPassCards(int player, Card[] cards) {
        HeartsProtocol.Message message = new HeartsProtocol.Message("passCards");
        message.cardIndices = new int[cards.length];
        for (int i = 0; i < cards.length; i++) {
            message.cardIndices[i] = ourCards.indexOf(cards[i]);
        }
        client.send(message);
        passingCards = new Card[3];
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        Action result = super.handleInput(keyStroke);
        if (result == Action.BACK_TO_MENU) client.close();
        return result;
    }

    @Override
    public Game newGame() {
        return new HeartsRemote(host, port);
    }

    @Override
    public Game restart() {
        return new HeartsRemote(host, port);
    }

    private void handleMessage(HeartsProtocol.Message message) {
        if (GameProtocol.TYPE_GAME_STATE.equals(message.type)) {
            applySnapshot(message);
        } else if ("resizeScreen".equals(message.type)) {
            resize();
        } else if ("showScores".equals(message.type)) {
            holdScores();
        } else if ("endGame".equals(message.type)) {
            endGame();
        } else {
            System.err.println("Unknown Hearts server message type: " + message.type);
        }
    }

    private void applySnapshot(HeartsProtocol.Message message) {
        try {
            if (message.playerIndex < 0
                    || message.playerIndex > 3
                    || message.hand == null
                    || message.playedCards == null
                    || message.scores == null
                    || message.scores.length != 4
                    || message.cardCounts == null
                    || message.cardCounts.length != 4) {
                throw new IllegalArgumentException("Invalid game-state fields");
            }

            localPlayer = message.playerIndex;
            ourCards = decodeCards(message.hand);
            playedCards = decodeCards(message.playedCards);
            currentPlayerturn = message.currentPlayer;
            startingPlayer = message.startingPlayer;
            remotePlayers = message.remotePlayers;
            gameState = HeartsEngine.GameState.valueOf(message.gameState);
            scores = new HashMap<>();
            for (int i = 0; i < 4; i++) {
                scores.put(i, message.scores[i]);
            }
            heartsBroken = message.heartsBroken;
            activeSuit = message.activeSuit == null ? null : Card.Suit.valueOf(message.activeSuit);
            deal = message.deal;
            trick = message.trick;
            for (int i = 0; i < 4; i++) {
                wonTricks.put(i, decodeCards(message.wonTricks.get(i)));
            }
            numCards = message.cardCounts.clone();

            for (int i = 0; i < passingCards.length; i++) {
                Card old = passingCards[i];
                if (old == null) continue;
                passingCards[i] =
                        ourCards.stream()
                                .filter(
                                        c ->
                                                c.getRank() == old.getRank()
                                                        && c.getSuit() == old.getSuit())
                                .findFirst()
                                .orElse(null);
            }

            handleUpdate();
            resize();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Received invalid game state from Hearts server: " + e.getMessage());
        }
    }

    private List<Card> decodeCards(List<HeartsProtocol.CardData> cards) {
        List<Card> decoded = new ArrayList<>();
        for (HeartsProtocol.CardData card : cards) {
            if (card == null) throw new IllegalArgumentException("Card data must not be null");
            decoded.add(card.toCard());
        }
        return decoded;
    }
}
