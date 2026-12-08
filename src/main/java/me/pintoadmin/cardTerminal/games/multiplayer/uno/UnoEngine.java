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

    private GameState state = GameState.PREGAME;

    public enum GameState {
        PREGAME,
        PLAYING,
        NEW_DEAL,
        ENDED
    }

    public UnoEngine(){
        this(new Random().nextLong());
    }

    public UnoEngine(long SEED){
        this.SEED = SEED;
        deck = new UnoDeck(SEED);

        server = new UnoServer(51337, this);

        // TODO: add autplay
    }

    public void start(){
        if (state == GameState.PREGAME) {
            newDeal();
            server.updateClients();
            autoplay.start();
        }
    }

    public void newDeal(){
        deck.shuffleAll();
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 4; j++) {
                hands[j].add(deck.drawCard());
            }
        }
    }

    public boolean playCard(int player, UnoCard card){
        if(currentPlayerTurn.get() != player) return false;
        if(!isCardPlayable(card)) return false;

        deck.discardCard(card);
        playerTurn++;
        return true;
    }

    public boolean isCardPlayable(UnoCard card){
        boolean sameColor = card.getColor() == activeColor;
        boolean sameRank = card.getRank() == activeRank;
        boolean isWild = card.getRank().isWild();

        return (sameColor || sameRank) || isWild;
    }

    public List<UnoCard> getCards(int player){
        return hands[player];
    }

    public List<UnoCard> getPlayableCards(List<UnoCard> cards){
        return cards.stream().filter(this::isCardPlayable).toList();
    }

    public Integer[] getCardAmounts(){
        return Arrays.stream(hands).map(List::size).toArray(Integer[]::new);
    }

    public GameState getState(){
        return state;
    }

    public int getCurrentPlayerTurn(){
        return currentPlayerTurn.get();
    }

    public boolean[] getRemotePlayers() {
        boolean[] arr = new boolean[4];
        for (int i = 0; i < 4; i++) {
            arr[i] = server.isRemotePlayerConnected(i);
        }
        return arr;
    }

    public UnoCard getTopCard(){
        return deck.getTopDiscard();
    }
}
