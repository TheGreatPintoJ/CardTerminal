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
        }
        return message;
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
