package me.pintoadmin.cardTerminal.games.multiplayer.golf;

import com.googlecode.lanterna.input.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;
import me.pintoadmin.cardTerminal.networking.*;

public class GolfRemote extends GolfLocal {
    private final String host;
    private final int port;
    private final GameClient<GolfProtocol.Message> client;

    public GolfRemote(String host, int port) {
        super(true);
        this.host = host;
        this.port = port;
        client =
                new GameClient<>(
                        "Golf", host, port, GolfProtocol.Message.class, this::handleMessage);
    }

    public GolfRemote(String host, int port, long seed) {
        this(host, port);
    }

    @Override
    public boolean isRemoteGame() {
        return true;
    }

    @Override
    protected void submitMoveCard() {
        GolfProtocol.Message message = new GolfProtocol.Message("moveCard");
        message.cardIndex = selectedCard;
        client.send(message);
    }

    @Override
    protected void submitDrawCard() {
        GolfProtocol.Message message = new GolfProtocol.Message("drawCard");
        client.send(message);
    }

    @Override
    protected void submitEndTurn() {
        GolfProtocol.Message message = new GolfProtocol.Message("endTurn");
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

    private void handleMessage(GolfProtocol.Message message) {
        switch (message.type) {
            case GameProtocol.TYPE_GAME_STATE -> applySnapshot(message);
            case "resizeScreen" -> resize();
            case "showScores" -> holdScores();
            case "endGame" -> endGame();
            case null, default ->
                    System.err.println("Unknown Uno server message type: " + message.type);
        }
    }

    private void applySnapshot(GolfProtocol.Message message) {
        try {
            if (message.playerIndex < 0
                    || message.playerIndex > 3
                    || message.stocks == null
                    || message.state == null
                    || message.scores == null
                    || message.players <= 0
                    || message.deal < 0
                    || message.deal > 9
                    || message.startingPlayer < 0
                    || message.startingPlayer > 3) {
                throw new IllegalArgumentException("Invalid game-state fields");
            }

            localPlayer = message.playerIndex;
            state = GolfEngine.GameState.valueOf(message.state);

            stocks = new ArrayList<>();
            for (GameProtocol.CardData[] stock : message.stocks) {
                List<GameProtocol.CardData> list = Arrays.stream(stock).toList();
                List<Card> cards = decodeCards(list);
                Card[] arr = cards.toArray(Card[]::new);
                stocks.add(arr);
            }
            topDiscard = message.topDiscard != null ? message.topDiscard.toCard() : null;
            scores = message.scores;
            players = message.players;
            turn = message.turn;
            deal = message.deal;

            handleUpdate();
            resize();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Received invalid game state from Hearts server: " + e.getMessage());
        }
    }

    private List<Card> decodeCards(List<GameProtocol.CardData> cards) {
        List<Card> decoded = new ArrayList<>();
        for (GameProtocol.CardData card : cards) {
            if (card == null) decoded.add(null);
            else decoded.add(card.toCard());
        }
        return decoded;
    }
}
