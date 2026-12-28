package me.pintoadmin.cardTerminal.games.multiplayer.golf;

import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.networking.*;

public class GolfEngine {
    private final Deck deck;
    private final GolfServer server;

    private final Timeline timeline = new Timeline("Golf engine timeline");

    private volatile boolean paused = false;

    private final List<Card[]> stocks = new ArrayList<>(); // Player:Cards

    /** NOTE: in count, not index */
    private final Supplier<Integer> numPlayers = stocks::size;

    private int startingPlayer = 0;
    private int playerTurn = 0;
    private final Supplier<Integer> currentPlayerTurn =
            () -> (startingPlayer + playerTurn) % numPlayers.get();
    private final Map<Integer, Integer> scores = new HashMap<>();
    private int deal = 0;
    private int drawsLeft = 1;

    private GameState state = GameState.PREGAME;

    public enum GameState {
        PREGAME,
        PLAYING,
        NEW_DEAL,
        ENDED
    }

    public GolfEngine() {
        this(new Random().nextLong());
    }

    public GolfEngine(long SEED) {
        this.deck = new Deck(SEED);
        server = new GolfServer(51337, this);
    }

    public synchronized void start() {
        if (state == GameState.PREGAME) {
            newDeal();
            server.updateClients();
        }
    }

    private void newDeal() {
        state = GameState.NEW_DEAL;
        for (Card[] arr : stocks) {
            for (Card card : arr) deck.discardCard(card);
            Arrays.fill(arr, null);
        }

        drawsLeft = 1;
        if (numPlayers.get() == 1) drawsLeft = Integer.MAX_VALUE;

        server.updateClients();
        server.resizeClients();

        deck.shuffleAll();

        Timeline.Sequence sequence = timeline.sequence();
        sequence.pause(150);

        for (int i = 0; i < numPlayers.get(); i++) {
            for (int j = 0; j < 6; j++) {
                int finalI = i;
                int finalJ = j;
                sequence.then(
                        () -> {
                            stocks.get(finalI)[finalJ] = deck.drawCard();
                            server.updateClients();
                            server.resizeClients();
                        });
                sequence.pause(150);
            }
        }
        sequence.then(
                () -> {
                    state = GameState.PLAYING;
                    deal++;
                });
        sequence.start();
    }

    public boolean moveCard(int player, int toIndex) {
        if (deck.getTopDiscard() == null) return false;
        if (player != currentPlayerTurn.get()) return false;
        if (player >= numPlayers.get()) return false;
        if (toIndex >= 6) return false;

        Card top = deck.getTopDiscard();
        deck.removeTopDiscard();

        deck.discardCard(stocks.get(player)[toIndex]);
        stocks.get(player)[toIndex] = top;

        int turn = currentPlayerTurn.get();
        server.updateClients();
        server.resizeClients();
        checkEndDeal(turn);
        return true;
    }

    public boolean drawCard(int player) {
        if (player != currentPlayerTurn.get()) return false;
        if (drawsLeft <= 0) return false;
        Card draw = deck.drawCard();
        if (draw == null) {
            deck.shuffleAll();
            draw = deck.drawCard();
        }
        draw.setFlipped(true);

        deck.discardCard(draw);

        drawsLeft--;

        int turn = currentPlayerTurn.get();
        server.updateClients();
        server.resizeClients();
        checkEndDeal(turn);
        return true;
    }

    public boolean endTurn(int player) {
        if (player != currentPlayerTurn.get()) return false;
        playerTurn++;
        drawsLeft = 1;

        server.updateClients();
        server.resizeClients();
        return true;
    }

    private boolean checkEndDeal(int player) {
        if (allFaceup(stocks.get(player))) {
            endDeal();
            return true;
        }
        return false;
    }

    private void endDeal() {
        for (int i = 0; i < numPlayers.get(); i++) {
            int preScore = scores.getOrDefault(i, 0);
            scores.put(i, preScore + score(stocks.get(i)));
        }

        if (deal >= 9) endGame();
        else {
            server.updateClients();
            server.showScoresClients();
            timeline.after(2000, this::newDeal);
        }
    }

    private boolean allFaceup(Card[] arr) {
        for (Card c : arr) {
            if (c == null) continue;
            if (!c.isFaceup()) return false;
        }
        return true;
    }

    public void endGame() {
        state = GameState.ENDED;
        paused = false;
        // Drop any pending pauses and stop the bot threads
        timeline.close();

        server.updateClients();
        server.endGameClients();

        server.deinit();
    }

    public int addPlayer() {
        int newPlayer = numPlayers.get();
        stocks.add(newPlayer, new Card[6]);
        for (int j = 0; j < 6; j++) {
            stocks.get(newPlayer)[j] = deck.drawCard();
        }
        return newPlayer;
    }

    private int score(Card[] cards) {
        int total = 0;
        for (Card card : cards) {
            if (card == null) continue;
            int i = Arrays.stream(cards).toList().indexOf(card);
            if ((i > 2 && cards[i - 3].getRank() == card.getRank())
                    || (i < 3 && cards[i + 3].getRank() == card.getRank())) {
                total += 0;
            } else {
                switch (card.getRank()) {
                    case ACE -> total += 1;
                    case TWO -> total -= 2;
                    case JACK, QUEEN -> total += 10;
                    case KING -> total += 0;
                    default -> total += card.getRank().toInt();
                }
            }
        }
        return total;
    }

    public Map<Integer, Integer> getScores() {
        return scores;
    }

    public GameState getState() {
        return state;
    }

    public int getDeal() {
        return deal;
    }

    public int getCurrentPlayerTurn() {
        return currentPlayerTurn.get();
    }

    public int getStartingPlayer() {
        return startingPlayer;
    }

    public int getPlayers() {
        return numPlayers.get();
    }

    public List<Card[]> getStocks() {
        return stocks;
    }

    public Card getTopDiscard() {
        return deck.getTopDiscard();
    }

    public GolfServer getServer() {
        return server;
    }
}
