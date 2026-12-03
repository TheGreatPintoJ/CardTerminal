package me.pintoadmin.cardTerminal.games.pyramid;

import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.gaps.*;

public class Pyramid extends Game {
    private final long SEED;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Timeline animations = new Timeline("Gaps animations");

    protected final Deck deck;
    protected final LinkedList<LinkedList<Card>> stock = new LinkedList<>(); // 2d, row:column:card

    private final LinkedList<PyramidMove> moves = new LinkedList<>();
    private final LinkedList<PyramidMove> movesUndone = new LinkedList<>();

    private final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    private final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    private int selectedColumn = 0;
    private int selectedRow = 0;
    private Card selectedCard;

    public Pyramid() {
        this(new Random().nextLong());
    }

    public Pyramid(long seed) {
        SEED = seed;
        this.deck = new Deck(seed);

        for (int i = 0; i < 7; i++) {
            LinkedList<Card> row = new LinkedList<>();
            for (int j = 1; j <= i; j++) {
                row.add(deck.drawCard());
            }
            stock.add(row);
        }

        resize();
    }

    private void drawGame() throws IOException {
        screen.clear();

        int W = WIDTH.get(), H = HEIGHT.get();

        int offsetX = W / 2;
        int offsetY = (H / 2) - (7 * (Card.height / 2));

        for (LinkedList<Card> row : stock) {
            int ri = stock.indexOf(row) + 1;
            for (Card card : row) {
                int ci = row.indexOf(card) + 1;
                int sx = (Card.width * row.size()) / 2;
                int sy = ri * (Card.height / 2);
                int x = sx - (Card.width * ci);

                card.draw(offsetX + x, offsetY + sy, ri == 7);
            }
        }

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    @Override
    public Game newGame() {
        return new Pyramid();
    }

    @Override
    public Game restart() {
        return new Pyramid(SEED);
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

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        return Action.NONE;
    }
}
