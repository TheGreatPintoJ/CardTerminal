package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.networking.*;

import java.util.*;
import java.util.function.*;

public class UnoEngine {
    private final long SEED;
    private final UnoDeck deck;

    private final UnoServer server;

    private Thread autoplay;

    private final Timeline timeline = new Timeline("Uno engine timeline");

    private volatile boolean paused = false;

    private final List<Card>[] hands =
            new ArrayList[] {
                    new ArrayList<Card>(),
                    new ArrayList<Card>(),
                    new ArrayList<Card>(),
                    new ArrayList<Card>()
            };

    private int startingPlayer = 0;
    private int playerTurn = 0;
    private final Supplier<Integer> currentPlayerTurn = () -> (startingPlayer + playerTurn) % 4;

    Function<Card, Card.Rank> sortByRank = Card::getRank;
    Function<Card.Rank, Integer> sortByValue = Card.Rank::toIntAceHigh;
    Comparator<Card> compareRankThenValue =
            Comparator.comparing(sortByRank.andThen(sortByValue)).reversed();

    private GameState state = GameState.PREGAME;

    public enum GameState {
        PREGAME,
        PASSING,
        TRICKS,
        ENDED
    }

    public UnoEngine(){
        this(new Random().nextLong());
    }

    public UnoEngine(long SEED){
        this.SEED = SEED;
        deck = new UnoDeck(SEED);

        server = new UnoServer(51337, this);
    }


}
