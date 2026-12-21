package me.pintoadmin.cardTerminal.games.multiplayer.trash;

import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;
import me.pintoadmin.cardTerminal.networking.*;

public class TrashEngine {
    private final Deck deck;
    private final TrashServer server;

    private final Timeline timeline = new Timeline("Trash engine timeline");

    private volatile boolean paused = false;

    private final List<Card[]> stocks = new ArrayList<>(); // Player:Cards
    private Card holdingCard = null;
    private final Map<Integer, Integer> progress =
            new HashMap<>(); // Player (integer) to amount dealt <11

    /** NOTE: in count, not index */
    private final Supplier<Integer> numPlayers = stocks::size;

    private int startingPlayer = 0;
    private int playerTurn = 0;
    private final Supplier<Integer> currentPlayerTurn =
            () -> (startingPlayer + playerTurn) % numPlayers.get();
    private int drawsLeft = 1;

    private TrashEngine.GameState state = TrashEngine.GameState.PREGAME;

    public enum GameState {
        PREGAME,
        PLAYING,
        NEW_DEAL,
        ENDED
    }

    public TrashEngine() {
        this(new Random().nextLong());
    }

    public TrashEngine(long SEED) {
        this.deck = new Deck(SEED);
        this.server = new TrashServer(51337, this);

        System.out.println("Trash engine started with seed: " + SEED);
    }

    public synchronized void start() {
        if (state == TrashEngine.GameState.PREGAME) {
            for (int i = 0; i < numPlayers.get(); i++) progress.put(i, 10);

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

        server.updateClients();
        server.resizeClients();

        deck.shuffleAll();

        Timeline.Sequence sequence = timeline.sequence();
        sequence.pause(150);

        for (int i = 0; i < numPlayers.get(); i++) {
            for (int j = 0; j < progress.get(i); j++) {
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
        sequence.then(() -> state = GameState.PLAYING);
        sequence.start();
    }

    public boolean moveCard(int player, int toIndex) {
        if (holdingCard == null) return false;
        if (player != currentPlayerTurn.get()) return false;
        if (player >= numPlayers.get()) return false;
        if (toIndex >= progress.get(player)) return false;

        if (holdingCard.getRank() != Card.Rank.KING && holdingCard.getRank().ordinal() != toIndex)
            return false;

        Card tempCard = stocks.get(player)[toIndex];
        stocks.get(player)[toIndex] = holdingCard;
        holdingCard = tempCard;

        int turn = currentPlayerTurn.get();
        if (checkEndTurn(turn)) {
            drawsLeft = 1;
            playerTurn++;
        }
        server.updateClients();
        server.resizeClients();
        checkEndDeal(turn);
        return true;
    }

    public boolean drawCard(int player) {
        if (player != currentPlayerTurn.get()) return false;
        if (drawsLeft <= 0) return false;

        deck.discardCard(holdingCard);
        holdingCard = deck.drawCard();
        if (holdingCard == null) {
            deck.shuffleAll();
            holdingCard = deck.drawCard();
        }

        drawsLeft--;

        int turn = currentPlayerTurn.get();
        if (checkEndTurn(turn)) {
            drawsLeft = 1;
            playerTurn++;
        }
        server.updateClients();
        server.resizeClients();
        checkEndDeal(turn);
        return true;
    }

    private boolean checkEndTurn(int player) {
        // if holding card is king, turn's not over (no exceptions)
        if (holdingCard.getRank() == Card.Rank.KING) return false;
        // if holding card's index is too high, next turn
        boolean idxTooHigh = holdingCard.getRank().ordinal() > progress.get(player) - 1;
        if (idxTooHigh) return true;
        Card c = stocks.get(player)[holdingCard.getRank().ordinal()];
        boolean isFaceup = c.isFaceup();
        boolean isKing = c.getRank() == Card.Rank.KING;
        // return if the card at the position of holdingCard (corresponding with ordinal) is
        // faceup and not a wild
        return (isFaceup && !isKing);
    }

    private boolean checkEndDeal(int player) {
        if (isInOrder(stocks.get(player))) {
            progress.put(player, progress.getOrDefault(player, 10) - 1);
            endDeal();
            return true;
        }
        return false;
    }

    private void endDeal() {
        if (progress.values().stream().anyMatch(i -> i <= 0)) endGame();
        else {
            server.updateClients();
            server.showScoresClients();
            timeline.after(2000, this::newDeal);
        }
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
        progress.put(newPlayer, 10);
        stocks.add(newPlayer, new Card[10]);
        for (int j = 0; j < 10; j++) {
            stocks.get(newPlayer)[j] = deck.drawCard();
        }
        return newPlayer;
    }

    private boolean isInOrder(Card[] arr) {
        for (int i = 0; i < arr.length; i++) {
            Card c = arr[i];
            if (c == null) continue;
            if (!c.isFaceup()) return false;
            int v = c.getRank().ordinal();
            if (v != Card.Rank.KING.ordinal() && v != i) return false;
        }
        return true;
    }

    public Card[] getStock(int player) {
        return stocks.get(player);
    }

    public GameState getState() {
        return state;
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

    public Card getHoldingCard() {
        return holdingCard;
    }

    public Map<Integer, Integer> getProgress() {
        return progress;
    }

    public TrashServer getServer() {
        return server;
    }
}
