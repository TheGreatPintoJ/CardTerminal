package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.networking.*;

public class UnoEngine {
    private final long SEED;
    private final UnoDeck deck;

    private final UnoServer server;

    private Thread autoplay;

    private final Timeline timeline = new Timeline("Uno engine timeline");

    private volatile boolean paused = false;

    private final List<UnoCard>[] hands =
            new ArrayList[] {
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>()
            };

    private int startingPlayer = 0;
    private int playerTurn = 0;
    private final Supplier<Integer> currentPlayerTurn = () -> (startingPlayer + playerTurn) % 4;

    private UnoCard.Color activeColor;
    private UnoCard.Rank activeRank;

    Function<Card, Card.Rank> sortByRank = Card::getRank;
    Function<Card.Rank, Integer> sortByValue = Card.Rank::toIntAceHigh;
    Comparator<Card> compareRankThenValue =
            Comparator.comparing(sortByRank.andThen(sortByValue)).reversed();

    private boolean[] callable = new boolean[] {false, false, false, false};

    private GameState state = GameState.PREGAME;
    private boolean reversed = false;
    private boolean waitingForWild = false;

    public enum GameState {
        PREGAME,
        PLAYING,
        NEW_DEAL,
        ENDED
    }

    public UnoEngine() {
        this(new Random().nextLong());
    }

    public UnoEngine(long SEED) {
        this.SEED = SEED;
        deck = new UnoDeck(SEED);

        server = new UnoServer(51337, this);

        autoplay =
                new Thread(
                        () -> {
                            // TODO: add autoplay
                        });
    }

    public void start() {
        if (state == GameState.PREGAME) {
            newDeal();
            server.updateClients();
            autoplay.start();
        }
    }

    public void newDeal() {
        state = GameState.NEW_DEAL;
        deck.shuffleAll();
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 4; j++) {
                // todo: add animation
                hands[j].add(deck.drawCard());
            }
        }
        state = GameState.PLAYING;
    }

    public boolean playCard(int player, UnoCard card) {
        if (currentPlayerTurn.get() != player) return false;
        if (!isCardPlayable(card)) return false;
        if (waitingForWild) return false;

        switch (card.getRank()) {
            case UnoCard.Rank.PLUS_TWO -> {
                for (int i = 0; i < 2; i++) hands[(player + 1) % 4].add(deck.drawCard());
            }
            case UnoCard.Rank.WILD_PLUS_FOUR -> {
                for (int i = 0; i < 4; i++) hands[(player + 1) % 4].add(deck.drawCard());
                waitingForWild = true;
            }
            case UnoCard.Rank.SKIP -> playerTurn++;
            case UnoCard.Rank.REVERSE -> reversed = !reversed;
            case UnoCard.Rank.WILD -> waitingForWild = true;
        }

        deck.discardCard(card);
        playerTurn++;

        if (hands[player].size() == 1) callable[player] = true;

        if (hands[player].isEmpty()) endDeal();

        return true;
    }

    public boolean call(int player) {
        if (callable[player]) {
            callable[player] = false;
            return true;
        } else {
            boolean didSomething = false;
            for (int i = 0; i < 4; i++) {
                if (callable[player]) {
                    // draw two cards
                    for (int j = 0; j < 2; j++) hands[player].add(deck.drawCard());
                    didSomething = true;
                }
            }
            return didSomething;
        }
    }

    public void endDeal() {
        int winner = getWinner();
        if (winner != -1) {
            // todo: check winner
        }
        for (int i = 0; i < 4; i++) hands[i].clear();

        // todo: update anim

        newDeal();
    }

    public void endGame() {}

    public int getWinner() {
        for (int i = 0; i < 4; i++) if (hands[i].isEmpty()) return i;
        return -1;
    }

    public boolean isCardPlayable(UnoCard card) {
        boolean sameColor = card.getColor() == activeColor;
        boolean sameRank = card.getRank() == activeRank;
        boolean isWild = card.getRank().isWild();

        return (sameColor || sameRank) || isWild;
    }

    public List<UnoCard> getCards(int player) {
        return hands[player];
    }

    public List<UnoCard> getPlayableCards(List<UnoCard> cards) {
        return cards.stream().filter(this::isCardPlayable).toList();
    }

    public Integer[] getCardAmounts() {
        return Arrays.stream(hands).map(List::size).toArray(Integer[]::new);
    }

    public GameState getState() {
        return state;
    }

    public int getCurrentPlayerTurn() {
        return currentPlayerTurn.get();
    }

    public boolean[] getRemotePlayers() {
        boolean[] arr = new boolean[4];
        for (int i = 0; i < 4; i++) {
            arr[i] = server.isRemotePlayerConnected(i);
        }
        return arr;
    }

    public UnoCard getTopCard() {
        return deck.getTopDiscard();
    }

    public UnoServer getServer() {
        return server;
    }
}
