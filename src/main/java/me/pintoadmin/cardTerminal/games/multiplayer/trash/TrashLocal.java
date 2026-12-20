package me.pintoadmin.cardTerminal.games.multiplayer.trash;

import static me.pintoadmin.cardTerminal.Main.g;

import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;

public class TrashLocal extends Game {
    private final long SEED;
    private final TrashEngine engine;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    private final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    private int selectedCard = 0;

    protected int localPlayer = 0;

    protected List<Card[]> stocks = new ArrayList<>(); // Player:Cards
    protected Card holdingCard = null;
    protected Map<Integer, Integer> progress =
            new HashMap<>(); // Player (integer) to amount dealt <11
    protected TrashEngine.GameState state = TrashEngine.GameState.PREGAME;
    protected int players;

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

    public void updateLocals() {
        stocks = engine.getStocks();
        holdingCard = engine.getHoldingCard();
        progress = engine.getProgress();
        state = engine.getState();
        players = engine.getPlayers();
    }

    private void drawGame() throws IOException {
        screen.clear();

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
        } else if (state == TrashEngine.GameState.PLAYING) {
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
                    int cX = sX + (Card.width * idx);
                    int cY = y + (idx > 5 ? Card.height : 0);

                    if (card == null) Card.drawCardSpace(cX, cY);
                    else card.draw(cX, cY);
                }
            }
        }

        Main.refresh(Screen.RefreshType.DELTA);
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

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        //        if (keyStroke.getKeyType() != KeyType.Escape) escapeCount = 0;
        boolean cursorValid =
                selectedCard >= 0
                        && (!stocks.isEmpty() && selectedCard < stocks.get(localPlayer).length);
        switch (keyStroke.getKeyType()) {
            case Escape:
            //                if (escapeCount < 2) {
            //                    escapeCount++;
            //                    resize();
            //                    return Action.NULL;
            //                } else {
            //                    animations.close();
            //                    if (!isRemoteGame()) engine.endGame();
            //                    return Action.BACK_TO_MENU;
            //                }
            case ArrowLeft:
                //                if (selectedCard > 0) selectedCard--;
                break;
            case ArrowRight:
                //                if (selectedCard < ourCards.size() - 1) selectedCard++;
                break;
            case Character:
                // Ignore cards while paused or if the cursor is stale (e.g. empty hand during the
                // score pause). An exception here would kill the key-handler thread.
                if (keyStroke.getCharacter() == ' ' && cursorValid) {
                    // TODO: fill out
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
}
