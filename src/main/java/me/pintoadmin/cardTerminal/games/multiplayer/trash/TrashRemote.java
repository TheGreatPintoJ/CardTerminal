package me.pintoadmin.cardTerminal.games.multiplayer.trash;

import com.googlecode.lanterna.input.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;
import me.pintoadmin.cardTerminal.networking.*;

public class TrashRemote extends TrashLocal {
    private final String host;
    private final int port;
    private final GameClient<TrashProtocol.Message> client;

    public TrashRemote(String host, int port) {
        super(true);
        this.host = host;
        this.port = port;
        client =
                new GameClient<>(
                        "Trash", host, port, TrashProtocol.Message.class, this::handleMessage);
    }

    public TrashRemote(String host, int port, long seed) {
        this(host, port);
    }

    @Override
    public boolean isRemoteGame() {
        return true;
    }

    @Override
    protected void submitMoveCard() {
        TrashProtocol.Message message = new TrashProtocol.Message("moveCard");
        message.cardIndex = selectedCard;
        client.send(message);
    }

    @Override
    protected void submitDrawCard() {
        TrashProtocol.Message message = new TrashProtocol.Message("drawCard");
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

    private void handleMessage(TrashProtocol.Message message) {
        switch (message.type) {
            case GameProtocol.TYPE_GAME_STATE -> applySnapshot(message);
            case "resizeScreen" -> resize();
            case "showScores" -> holdScores();
            case "endGame" -> endGame();
            case null, default ->
                    System.err.println("Unknown Uno server message type: " + message.type);
        }
    }

    private void applySnapshot(TrashProtocol.Message message) {
        try {
            if (message.playerIndex < 0
                    || message.playerIndex > 3
                    || message.stocks == null
                    || message.currentPlayer < 0
                    || message.currentPlayer > 3
                    || message.state == null
                    || message.progress == null
                    || message.players <= 0
                    || message.startingPlayer < 0
                    || message.startingPlayer > 3) {
                throw new IllegalArgumentException("Invalid game-state fields");
            }

            localPlayer = message.playerIndex;
            state = TrashEngine.GameState.valueOf(message.state);

            stocks = new ArrayList<>();
            for (GameProtocol.CardData[] stock : message.stocks) {
                List<GameProtocol.CardData> list = Arrays.stream(stock).toList();
                List<Card> cards = decodeCards(list);
                Card[] arr = cards.toArray(Card[]::new);
                stocks.add(arr);
            }
            holdingCard = message.holdingCard != null ? message.holdingCard.toCard() : null;
            progress = message.progress;
            players = message.players;

            handleUpdate();
            resize();
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Received invalid game state from Hearts server: " + e.getMessage());
        }
    }

    private List<Card> decodeCards(List<TrashProtocol.CardData> cards) {
        List<Card> decoded = new ArrayList<>();
        for (TrashProtocol.CardData card : cards) {
            if (card == null) decoded.add(null);
            else decoded.add(card.toCard());
        }
        return decoded;
    }
}
