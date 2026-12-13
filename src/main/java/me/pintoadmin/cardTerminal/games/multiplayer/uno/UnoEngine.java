package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.networking.*;

public class UnoEngine {
    private final UnoDeck deck;

    private final UnoServer server;

    private final Thread autoplay;
    private final Thread autocall;

    private final Timeline timeline = new Timeline("Uno engine timeline");

    private volatile boolean paused = false;

    @SuppressWarnings("unchecked")
    private final List<UnoCard>[] hands =
            new ArrayList[] {
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>(),
                new ArrayList<UnoCard>()
            };

    private final int startingPlayer = 0;
    private volatile int playerTurn = 0;
    private final Supplier<Integer> currentPlayerTurn =
            () -> Math.floorMod(startingPlayer + playerTurn, 4);

    private final Supplier<UnoCard.Color> activeColor;
    private final Supplier<UnoCard.Rank> activeRank;

    private boolean[] callable = new boolean[] {false, false, false, false};
    private boolean[] calling = new boolean[] {false, false, false, false};
    private final int[] wonDeals = new int[] {0, 0, 0, 0};

    private final int endingScore;

    private GameState state = GameState.PREGAME;
    private boolean reversed = false;
    private boolean waitingForWild = false;

    public enum GameState {
        PREGAME,
        PLAYING,
        NEW_DEAL,
        ENDED
    }

    public UnoEngine(long SEED, int endingScore) {
        this.endingScore = endingScore;
        deck = new UnoDeck(SEED);

        activeColor = () -> deck.getTopDiscard() != null ? deck.getTopDiscard().getColor() : null;
        activeRank = () -> deck.getTopDiscard() != null ? deck.getTopDiscard().getRank() : null;

        server = new UnoServer(51337, this);

        autoplay =
                new Thread(
                        () -> {
                            int lastTurn = -1;
                            while (state != GameState.ENDED
                                    && !Thread.currentThread().isInterrupted()) {
                                int turnTracking = playerTurn;
                                int turn = currentPlayerTurn.get();
                                if (paused || lastTurn == turnTracking) {
                                    if (!Timeline.sleep(UnoTiming.BOT_POLL)) return;
                                    continue;
                                }
                                if (state == GameState.PLAYING) {
                                    if (!server.isRemotePlayerConnected(turn)) {
                                        if (!Timeline.sleep(UnoTiming.ms(UnoTiming.BOT_PLAY)))
                                            return;
                                        if (paused) continue;

                                        if (waitingForWild) {
                                            selectColor(
                                                    turn,
                                                    UnoCard.Color.values()[
                                                            new Random(SEED)
                                                                    .nextInt(
                                                                            UnoCard.Color.values()
                                                                                            .length
                                                                                    - 2)]);
                                            lastTurn = turnTracking;
                                        } else {
                                            List<UnoCard> all = getCards(turn);
                                            if (all.isEmpty()) continue;
                                            List<UnoCard> playable = getPlayableCards(hands[turn]);

                                            if (playable.isEmpty()) {
                                                drawCard(turn);
                                                lastTurn = turnTracking;
                                            } else {
                                                UnoCard card;

                                                if (playable.size() == 1)
                                                    card = playable.getFirst();
                                                else
                                                    card =
                                                            playable.get(
                                                                    new Random(SEED)
                                                                            .nextInt(
                                                                                    playable.size()
                                                                                            - 1));
                                                if (playCard(turn, card))
                                                    if (!waitingForWild) lastTurn = turnTracking;
                                            }

                                            // ensure the bot calls at a random point under
                                            // BOT_MAX_SELF_CALL if they have one card left
                                            if (callable[turn])
                                                timeline.after(
                                                        new Random(SEED)
                                                                .nextLong(
                                                                        UnoTiming
                                                                                .BOT_MAX_SELF_CALL),
                                                        () -> {
                                                            if (callable[turn]) call(turn);
                                                        });
                                        }
                                    }
                                }
                            }
                        });

        autocall =
                new Thread(
                        () -> {
                            while (state != GameState.ENDED
                                    && !Thread.currentThread().isInterrupted()) {
                                int bot = 0;
                                int target = new Random(SEED).nextInt(4);
                                // ensure a valid bot
                                while (!server.isRemotePlayerConnected(bot))
                                    bot = new Random(SEED).nextInt(4);

                                try {
                                    //noinspection BusyWait
                                    Thread.sleep(UnoTiming.BOT_CALL);
                                } catch (InterruptedException e) {
                                    System.out.println("Ignored exception: " + e.getMessage());
                                }

                                if (callable[target]) call(bot);
                            }
                        });
    }

    public void start() {
        if (state == GameState.PREGAME) {
            newDeal();
            server.updateClients();
            autoplay.start();
            autocall.start();
        }
    }

    private void sortCards() {
        for (List<UnoCard> hand : hands) {
            hand.sort(Comparator.comparing(UnoCard::getColor).thenComparing(UnoCard::getRank));
        }
    }

    public void newDeal() {
        state = GameState.NEW_DEAL;
        callable = new boolean[] {false, false, false, false};
        calling = new boolean[] {false, false, false, false};
        reversed = false;
        waitingForWild = false;
        deck.shuffleAll();
        for (List<UnoCard> hand : hands) hand.clear();
        timeline.sequence()
                .frames(
                        28,
                        150,
                        f -> {
                            int player = f % 4;
                            hands[player].add(deck.drawCard());
                            server.updateClients();
                            server.resizeClients();
                        })
                .then(
                        () -> {
                            sortCards();
                            while (deck.getTopDiscard() == null
                                    || deck.getTopDiscard().getRank().isAction())
                                deck.discardCard(deck.drawCard());
                            state = GameState.PLAYING;
                            server.updateClients();
                            server.resizeClients();
                        })
                .start();
    }

    public boolean playCard(int player, UnoCard card) {
        if (currentPlayerTurn.get() != player) return false;
        if (!isCardPlayable(card)) return false;
        if (waitingForWild) return false;

        switch (card.getRank()) {
            case UnoCard.Rank.PLUS_TWO -> drawCard((player + 1) % 4, 2, true);
            case UnoCard.Rank.WILD_PLUS_FOUR -> {
                waitingForWild = true;
                drawCard((player + 1) % 4, 4, true);
            }
            case UnoCard.Rank.SKIP -> nextTurn();
            case UnoCard.Rank.REVERSE -> reversed = !reversed;
            case UnoCard.Rank.WILD -> waitingForWild = true;
        }

        hands[player].remove(card);
        deck.discardCard(card);
        nextTurn();

        callable[player] = hands[player].size() == 1;
        if (hands[player].isEmpty() && !callable[player]) endDeal();

        return true;
    }

    public void selectColor(int player, UnoCard.Color color) {
        if (player != getCurrentPlayerTurn()) return;
        if (!waitingForWild) return;

        deck.getTopDiscard().setWildColor(color);
        waitingForWild = false;

        nextTurn();
    }

    public void drawCard(int player) {
        drawCard(player, 1, true);
    }

    public void drawCard(int player, int amount, boolean nextTurn) {
        timeline.sequence()
                .frames(
                        amount,
                        500,
                        _ -> {
                            UnoCard card = deck.drawCard();
                            while (card == null || card.getRank().isAction()) {
                                deck.shuffleAllButLast();
                                card = deck.drawCard();
                            }
                            hands[player].add(card);
                            callable[player] = hands[player].size() == 1;
                            server.updateClients();
                            server.resizeClients();
                        })
                .pause(250)
                .then(
                        () -> {
                            sortCards();
                            if (nextTurn) nextTurn();
                        })
                .start();
    }

    private void nextTurn() {
        if (!waitingForWild) {
            if (reversed) playerTurn--;
            else playerTurn++;
        }

        server.updateClients();
        server.resizeClients();
    }

    public boolean call(int player) {
        timeline.sequence()
                .then(
                        () -> {
                            calling[player] = true;
                            server.updateClients();
                            server.resizeClients();
                        })
                .pause(3000)
                .then(() -> calling[player] = false)
                .start();
        boolean res = false;
        if (callable[player]) {
            callable[player] = false;
            res = true;
        } else {
            for (int i = 0; i < 4; i++) {
                if (callable[i]) {
                    // draw two cards
                    for (int j = 0; j < 2; j++) hands[i].add(deck.drawCard());
                    res = true;
                }
            }
        }
        if (!res) for (int j = 0; j < 2; j++) hands[player].add(deck.drawCard());
        server.updateClients();
        server.resizeClients();
        return res;
    }

    public void showScores() {
        server.endRoundClients();
        server.resizeClients();
    }

    public void endDeal() {
        int winner = getWinner();
        if (winner != -1) wonDeals[winner]++;
        for (int i = 0; i < 4; i++) hands[i].clear();

        if (wonDeals[winner] >= endingScore) {
            endGame();
            return;
        }

        timeline.sequence()
                .pause(1000)
                .then(this::showScores)
                .pause(3000)
                .then(this::newDeal)
                .start();
    }

    public void endGame() {
        state = GameState.ENDED;
        paused = false;
        // Drop any pending pauses and stop the bot thread
        timeline.close();
        if (Thread.currentThread() != autoplay) autoplay.interrupt();

        server.updateClients();
        server.endGameClients();

        server.deinit();
    }

    public int getWinner() {
        for (int i = 0; i < 4; i++) if (hands[i].isEmpty()) return i;
        return -1;
    }

    public boolean isCardPlayable(UnoCard card) {
        boolean sameColor = card.getColor() == activeColor.get();
        boolean sameRank = card.getRank() == activeRank.get();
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

    public boolean[] getCalling() {
        return calling;
    }

    public int[] getWonDeals() {
        return wonDeals;
    }

    public int getStartingPlayer() {
        return startingPlayer;
    }

    public int getCurrentPlayerTurn() {
        return currentPlayerTurn.get();
    }

    public boolean isWaitingForWild() {
        return waitingForWild;
    }

    public boolean[] getRemotePlayers() {
        boolean[] arr = new boolean[4];
        for (int i = 0; i < 4; i++) {
            arr[i] = server.isRemotePlayerConnected(i);
        }
        return arr;
    }

    public UnoCard getTopDiscard() {
        return deck.getTopDiscard();
    }

    public UnoServer getServer() {
        return server;
    }
}
