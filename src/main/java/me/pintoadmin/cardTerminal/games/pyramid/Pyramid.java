package me.pintoadmin.cardTerminal.games.pyramid;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.gaps.*;

class Pyramid extends Game {
    private final long SEED;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Timeline animations = new Timeline("Pyramid animations");

    protected final Deck deck;
    protected int deckCycles = 0;
    protected final Card[][] stock = new Card[7][]; // 2d, row:column:card

    private final LinkedList<PyramidMove> moves = new LinkedList<>();
    private final LinkedList<PyramidMove> movesUndone = new LinkedList<>();

    private final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    private final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    private int selectedRow = stock.length - 1;
    private int selectedColumn = 0;
    private boolean selectedDiscard = false;
    private Card selectedCard;

    public Pyramid() {
        this(new Random().nextLong());
    }

    public Pyramid(long seed) {
        SEED = seed;
        this.deck = new Deck(seed);

        for (int row = 0; row < stock.length; row++) {
            stock[row] = new Card[row + 1];
            for (int column = 0; column < stock[row].length; column++) {
                stock[row][column] = deck.drawCard();
            }
        }

        resize();
    }

    private synchronized void drawGame() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);

        int W = WIDTH.get(), H = HEIGHT.get();

        deck.drawDeck(W / 2 - Card.width, H - Card.height);
        if (deck.getTopDiscard() != null) {
            if (selectedDiscard) deck.getTopDiscard().setTextColor(TextColor.ANSI.YELLOW);
            else deck.getTopDiscard().setTextColor(TextColor.ANSI.WHITE);
            if (deck.getTopDiscard() == selectedCard)
                deck.getTopDiscard().setTextColor(TextColor.ANSI.GREEN);
        }
        deck.drawDiscard(W / 2, H - Card.height);

        int offsetX = W / 2;
        int offsetY = (H / 2) - (7 * (Card.height / 2));

        for (int row = 0; row < stock.length; row++) {
            for (int column = 0; column < stock[row].length; column++) {
                Card card = stock[row][column];
                if (card == null) continue;

                int sx = (Card.width * stock[row].length) / 2;
                int sy = (row + 1) * (Card.height / 2);
                int x = sx - (Card.width * (column + 1));

                boolean uncovered = isUncovered(row, column);
                card.setTextColor(
                        row == selectedRow && column == selectedColumn && !selectedDiscard
                                ? TextColor.ANSI.YELLOW
                                : TextColor.ANSI.WHITE);
                if (card == selectedCard && !selectedDiscard)
                    card.setTextColor(TextColor.ANSI.GREEN);
                card.draw(offsetX + x, offsetY + sy, uncovered);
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
        if (keyStroke.getKeyType() == KeyType.Escape) {
            return Action.BACK_TO_MENU;
        } else if (keyStroke.getKeyType().name().contains("Arrow")) {
            selectedDiscard = false;
            switch (keyStroke.getKeyType()) {
                case ArrowRight -> {
                    moveSelection(-1);
                }
                case ArrowLeft -> {
                    moveSelection(1);
                }
            }
        } else if (keyStroke.getKeyType() == KeyType.Character) {
            char c = keyStroke.getCharacter();
            switch (c) {
                case ' ' -> {
                    if (selectedCard == null) {
                        if ((selectedDiscard
                                        && deck.getTopDiscard() != null
                                        && deck.getTopDiscard().getRank() == Card.Rank.KING)
                                || (getCardFromSelection() != null
                                        && getCardFromSelection().getRank() == Card.Rank.KING)) {
                            PyramidMove move =
                                    new PyramidMove(
                                            this,
                                            PyramidMove.Type.SINGLE,
                                            selectedDiscard
                                                    ? null
                                                    : new Integer[] {selectedRow, selectedColumn},
                                            null);
                            move.execute();
                            moves.add(move);
                            movesUndone.clear();
                        } else {
                            if (selectedDiscard && deck.getTopDiscard() != null)
                                selectedCard = deck.getTopDiscard();
                            else selectedCard = getCardFromSelection();
                        }
                    } else {
                        PyramidMove move =
                                new PyramidMove(
                                        this,
                                        PyramidMove.Type.PAIR,
                                        findCard(selectedCard),
                                        new Integer[] {selectedRow, selectedColumn});
                        move.execute();
                        moves.add(move);
                        selectedCard = null;
                        movesUndone.clear();
                    }
                }
                case '`' -> {
                    PyramidMove move = new PyramidMove(this, PyramidMove.Type.DRAW, null, null);
                    move.execute();
                    moves.add(move);
                    movesUndone.clear();
                    selectedCard = null;
                }
                case '[' -> {
                    if (moves.isEmpty()) break;
                    PyramidMove move = moves.removeLast();
                    move.undo();
                    movesUndone.add(move);
                }
                case ']' -> {
                    if (movesUndone.isEmpty()) break;
                    PyramidMove move = movesUndone.removeLast();
                    move.execute();
                    moves.add(move);
                }
            }
        } else if (keyStroke.getKeyType() == KeyType.Tab) {
            selectedDiscard = !selectedDiscard;
        } else if (keyStroke.getKeyType() == KeyType.F10) {
            return Action.NEW_GAME;
        } else if (keyStroke.getKeyType() == KeyType.F12) {
            return Action.RESTART;
        }
        if (checkWin()) Main.getInstance().setCurrentScreen(new PyramidWin(this));
        resize();
        return Action.NONE;
    }

    private boolean checkWin() {
        return stock[0][0] == null;
    }

    private boolean isUncovered(int row, int column) {
        return row == stock.length - 1
                || (stock[row + 1][column] == null && stock[row + 1][column + 1] == null);
    }

    private void moveSelection(int direction) {
        int column = selectedColumn + direction;
        while (column >= 0 && column < stock[stock.length - 1].length) {
            for (int row = 0; row < stock.length; row++) {
                if (column < stock[row].length
                        && stock[row][column] != null
                        && isUncovered(row, column)) {
                    selectedColumn = column;
                    selectedRow = row;
                    return;
                }
            }
            column += direction;
        }
    }

    protected Card getCardFromSelection() {
        Card card = null;
        if (stock[selectedRow] != null)
            if (stock[selectedRow][selectedColumn] != null)
                card = stock[selectedRow][selectedColumn];
        return card;
    }

    protected Card getCard(Integer[] loc) {
        Card card = null;
        if (loc != null && loc[0] != null && stock[loc[0]] != null) {
            if (loc[1] != null && stock[loc[0]][loc[1]] != null) {
                card = stock[loc[0]][loc[1]];
            }
        }
        return card;
    }

    protected Integer[] findCard(Card card) {
        Integer[] location = new Integer[2];
        for (int row = 0; row < stock.length; row++) {
            for (int col = 0; col < stock[row].length; col++) {
                if (stock[row][col] == card) location = new Integer[] {row, col};
            }
        }
        if (location[0] != null && location[1] != null) return location;
        else return null;
    }

    public Pyramid.Stats newStats() {
        return new Pyramid.Stats();
    }

    public class Stats {
        public final String seed = String.valueOf(Pyramid.this.SEED);
        public final int moves = Pyramid.this.moves.size();
        public final int deckCycles = Pyramid.this.deckCycles;
        public final long elapsed = Pyramid.this.time.get();
        public final String time =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-yyyy, hh:mm:ss a"));
    }
}
