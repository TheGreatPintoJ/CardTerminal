package me.pintoadmin.cardTerminal.games.multiplayer.trash;

import static me.pintoadmin.cardTerminal.Main.g;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;
import me.pintoadmin.cardTerminal.screens.*;

public class TrashLocal extends Game {
    private final long SEED;
    private final TrashEngine engine;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Timeline animations = new Timeline("Trash Local animations");

    private final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    private final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    private int escapeCount = 0;
    protected int selectedCard = 0;
    protected int localPlayer = 0;
    private volatile boolean holdingEnd = false;

    protected List<Card[]> stocks = new ArrayList<>(); // Player:Cards
    protected Card holdingCard = null;
    protected Map<Integer, Integer> progress =
            new HashMap<>(); // Player (integer) to amount dealt <11
    protected TrashEngine.GameState state = TrashEngine.GameState.PREGAME;
    protected int players;
    protected int turn;

    private EndScreen endScreen;

    public TrashLocal() {
        this(new Random().nextLong());
    }

    public TrashLocal(long SEED) {
        this.SEED = SEED;
        this.engine = new TrashEngine(SEED);

        engine.addPlayer();
        engine.getServer().addLocalClient(this);
        updateLocals();

        resize();
    }

    public TrashLocal(boolean remote) {
        SEED = 0;
        engine = null;
        players = 1;
    }

    public void updateLocals() {
        stocks = engine.getStocks();
        holdingCard = engine.getHoldingCard();
        progress = engine.getProgress();
        state = engine.getState();
        players = engine.getPlayers();
        turn = engine.getCurrentPlayerTurn();
        handleUpdate();
    }

    protected void handleUpdate() {
        holdingEnd = false;
    }

    private void drawGame() throws IOException {
        if (holdingEnd) {
            showScores();
            return;
        }
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);

        int W = WIDTH.get(), H = HEIGHT.get();

        if (state == TrashEngine.GameState.PREGAME) {
            Main.drawText(W / 2, H / 2 - 1, "Players:");
            for (int i = 0; i < players; i++) {
                Main.drawText(
                        W / 2,
                        H / 2 + i,
                        "Player " + i + " - " + (i == localPlayer ? "Local" : "Connected"));
            }

            if (!isRemoteGame()) Main.drawText(W / 2, H / 2 + 5, "Press enter to start game");
        } else if (state == TrashEngine.GameState.PLAYING
                || state == TrashEngine.GameState.NEW_DEAL) {
            Card.drawCardBack(
                    (W / 2) - (Card.width / 2) - 1, H - Card.height, TextColor.ANSI.WHITE);
            if (holdingCard == null)
                Card.drawCardSpace((W / 2) + (Card.width / 2), H - Card.height);
            else holdingCard.draw((W / 2) + (Card.width / 2), H - Card.height, true);

            int columns = Math.max(1, Math.min(3, (int) Math.ceil(Math.sqrt(players))));
            int rows = Math.max(1, (players + columns - 1) / columns);
            for (int i = 0; i < players; i++) {
                int column = i % columns;
                int row = i / columns;
                int x = (column * W / columns + (column + 1) * W / columns) / 2;
                int y = (row * H / rows + (row + 1) * H / rows) / 2;

                int sX = x - (Card.width * 25 / 10);
                int sY = y - Card.height;
                for (Card card : stocks.get(i)) {
                    int idx = indexOf(stocks.get(i), card);
                    int cX = sX + (Card.width * (idx % 5));
                    int cY = sY + (idx > 4 ? Card.height : 0);

                    if (card == null) Card.drawCardSpace(cX, cY);
                    else {
                        if (selectedCard == idx && i == localPlayer)
                            card.setTextColor(
                                    turn == localPlayer
                                            ? TextColor.ANSI.YELLOW
                                            : Main.dimColor(TextColor.ANSI.WHITE, 0.5f));
                        else card.setTextColor(TextColor.ANSI.WHITE);

                        card.draw(cX, cY);
                        if (!card.isFaceup()) {
                            g.enableModifiers(SGR.REVERSE);
                            g.putString(
                                    cX + (Card.width / 2),
                                    cY + (Card.height / 2),
                                    String.valueOf(idx + 1));
                            g.disableModifiers(SGR.REVERSE);
                        }
                    }
                }
            }
        } else if (state == TrashEngine.GameState.ENDED) {
            if (endScreen == null) {
                endScreen = new TrashEnd(this);
                Main.getInstance().setCurrentScreen(endScreen);
                holdingEnd = false;
            } else endScreen.show();
        }

        if (escapeCount > 0) {
            g.setForegroundColor(TextColor.ANSI.RED);
            int timesLeft = 2 - escapeCount + 1;
            Main.drawTextLeft(
                    0,
                    H - 1,
                    "Press escape "
                            + timesLeft
                            + " more time"
                            + (timesLeft == 1 ? "" : "s")
                            + " to leave");
            g.setForegroundColor(TextColor.ANSI.WHITE);
        }

        Main.refresh(Screen.RefreshType.DELTA);
    }

    public synchronized void showScores() {
        try {
            screen.clear();
            int W = WIDTH.get(), H = HEIGHT.get();

            g.enableModifiers(SGR.BOLD);
            Main.drawText(W / 2, H / 2 - 7, "End of round progress");

            Map<Integer, Integer> scores = this.progress;
            Map<Integer, Integer> sorted =
                    scores.entrySet().stream()
                            .sorted(Map.Entry.comparingByValue())
                            .collect(
                                    Collectors.toMap(
                                            Map.Entry::getKey,
                                            Map.Entry::getValue,
                                            (oldValue, _) -> oldValue,
                                            LinkedHashMap::new));

            int i = 0;
            for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {
                int player = entry.getKey();
                int value = entry.getValue();

                String name = "Player " + player;
                if (player == localPlayer) name = "You";
                Main.drawTextLeft(W / 2 - 11, H / 2 - 4 + i, name);
                Main.drawTextRight(W / 2 + 5, H / 2 - 4 + i, String.valueOf(value));

                i++;
            }

            g.disableModifiers(SGR.BOLD);
            Main.refresh(Screen.RefreshType.COMPLETE);
        } catch (IOException e) {
            System.err.println("IOException: " + e.getMessage());
        }
    }

    public void holdScores() {
        holdingEnd = true;
        resize();
    }

    public void endGame() {
        holdingEnd = false;
        resize();
    }

    @Override
    public Game newGame() {
        return new TrashLocal();
    }

    @Override
    public Game restart() {
        return new TrashLocal(SEED);
    }

    @Override
    public long getSeed() {
        return SEED;
    }

    @Override
    public void resize() {
        try {
            drawGame();
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
    }

    protected boolean isRemoteGame() {
        return false;
    }

    protected void submitDrawCard() {
        engine.drawCard(localPlayer);
    }

    protected void submitMoveCard() {
        engine.moveCard(localPlayer, selectedCard);
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        if (keyStroke.getKeyType() != KeyType.Escape) escapeCount = 0;
        boolean cursorValid =
                selectedCard >= 0
                        && (!stocks.isEmpty() && selectedCard < stocks.get(localPlayer).length);
        switch (keyStroke.getKeyType()) {
            case Escape:
                if (escapeCount < 2) {
                    escapeCount++;
                    resize();
                    return Action.NULL;
                } else {
                    animations.close();
                    if (!isRemoteGame()) engine.endGame();
                    return Action.BACK_TO_MENU;
                }
            case ArrowLeft:
                if (selectedCard > 0) selectedCard--;
                break;
            case ArrowRight:
                if (selectedCard < progress.get(localPlayer) - 1) selectedCard++;
                break;
            case ArrowUp:
                if (selectedCard > 4) selectedCard -= 5;
                break;
            case ArrowDown:
                if (selectedCard < 5) selectedCard += 5;
                break;
            case Character:
                // Ignore cards while paused or if the cursor is stale (e.g. empty hand during the
                // score pause). An exception here would kill the key-handler thread.
                if (keyStroke.getCharacter() == ' ' && cursorValid) {
                    submitMoveCard();
                } else if (keyStroke.getCharacter() == '`') {
                    submitDrawCard();
                }
                break;
            case Tab:
                resize();
                return Action.NONE;
            case Enter:
                if (state == TrashEngine.GameState.PREGAME) {
                    if (!isRemoteGame()) engine.start();
                }
                break;
        }
        resize();
        return Action.NONE;
    }

    private int indexOf(Object[] arr, Object obj) {
        int i = 0;
        for (Object e : arr) {
            if (e == obj) return i;
            i++;
        }
        return -1;
    }

    public Stats newStats() {
        return new TrashLocal.Stats();
    }

    @SuppressWarnings("unused")
    public class Stats {
        public final String seed = String.valueOf(TrashLocal.this.SEED);
        public final int player = TrashLocal.this.localPlayer;
        public final int winner =
                Collections.min(progress.entrySet(), Map.Entry.comparingByValue()).getKey();
        public final long elapsed = TrashLocal.this.time.get();
        public final String time =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-yyyy, hh:mm:ss a"));
        public final boolean remote = localPlayer != 0;
    }
}
