package me.pintoadmin.cardTerminal.games.gaps;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;

public class Gaps extends Game {
    private final long SEED;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Deck deck;
    private final LinkedList<LinkedList<Card>> stock = new LinkedList<>(); // 2d, row:column:card
    private final Supplier<List<Integer[]>> spaces =
            () -> { // BACKWARDS - Y:X (row:column)
                List<Integer[]> finalList = new ArrayList<>();
                for (LinkedList<Card> row : stock) {
                    int ci = 0;
                    for (Card card : row) {
                        if (card == null) {
                            Integer[] coords = new Integer[2];
                            coords[0] = stock.indexOf(row);
                            coords[1] = ci;
                            finalList.add(coords);
                        }
                        ci++;
                    }
                }
                return finalList;
            };
    private final LinkedList<GapsMove> moves = new LinkedList<>();
    private final LinkedList<GapsMove> movesUndone = new LinkedList<>();

    private final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    private final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    private int selectedColumn = 0;
    private int selectedRow = 0;
    private Card selectedCard;
    private int selectedSpace = 0;

    public Gaps() {
        this(new Random().nextLong());
    }

    public Gaps(long SEED) {
        this.SEED = SEED;

        deck = new Deck(SEED);

        List<Card> aces = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            LinkedList<Card> thisColumn = new LinkedList<>();
            thisColumn.add(null);
            for (int column = 0; column < 13; column++) {
                thisColumn.add(deck.drawCard());
            }
            List<Card> newAces =
                    thisColumn.stream()
                            .filter(c -> c != null && c.getRank() == Card.Rank.ACE)
                            .toList();
            aces.addAll(newAces);
            for (Card card : newAces) {
                thisColumn.set(thisColumn.indexOf(card), null);
            }
            stock.add(thisColumn);
        }
        aces.sort(Comparator.comparing(Card::getSuit));
        for (List<Card> row : stock) {
            row.set(0, aces.getFirst());
            aces.removeFirst();
        }

        resize();
    }

    private void drawGame() throws IOException {
        screen.clear();

        int W = WIDTH.get(), H = HEIGHT.get();

        for (LinkedList<Card> row : stock) {
            int ri = stock.indexOf(row);
            int ci = 0;
            for (Card card : row) {
                if (card != null) {
                    if (card == selectedCard) card.setTextColor(TextColor.ANSI.GREEN);
                    else if (ri == selectedRow && ci == selectedColumn)
                        card.setTextColor(TextColor.ANSI.YELLOW);
                    else card.setTextColor(TextColor.ANSI.WHITE);
                    card.draw(Card.width * ci, Card.height * ri, true);
                } else {
                    if (ri == selectedRow && ci == selectedColumn)
                        Card.drawCardSpace(Card.width * ci, Card.height * ri, TextColor.ANSI.CYAN);
                    else Card.drawCardSpace(Card.width * ci, Card.height * ri);
                }
                ci++;
            }
        }

        screen.refresh(Screen.RefreshType.DELTA);
    }

    @Override
    public Game newGame() {
        return new Gaps();
    }

    @Override
    public Game restart() {
        return new Gaps(SEED);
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
            List<Integer[]> spaces = this.spaces.get();
            switch (keyStroke.getKeyType()) {
                case ArrowRight -> {
                    if (selectedCard == null) {
                        if (selectedColumn < 13) selectedColumn++;
                    } else {
                        if (selectedSpace < 3) selectedSpace++;
                        selectedRow = spaces.get(selectedSpace)[0];
                        selectedColumn = spaces.get(selectedSpace)[1];
                    }
                }
                case ArrowLeft -> {
                    if (selectedCard == null) {
                        if (selectedColumn > 0) selectedColumn--;
                    } else {
                        if (selectedSpace > 0) selectedSpace--;
                        selectedRow = spaces.get(selectedSpace)[0];
                        selectedColumn = spaces.get(selectedSpace)[1];
                    }
                }
                case ArrowUp -> {
                    if (selectedCard == null) {
                        if (selectedRow > 0) selectedRow--;
                    } else {
                        if (selectedSpace > 0) selectedSpace--;
                        selectedRow = spaces.get(selectedSpace)[0];
                        selectedColumn = spaces.get(selectedSpace)[1];
                    }
                }
                case ArrowDown -> {
                    if (selectedCard == null) {
                        if (selectedRow < 3) selectedRow++;
                    } else {
                        if (selectedSpace < 3) selectedSpace++;
                        selectedRow = spaces.get(selectedSpace)[0];
                        selectedColumn = spaces.get(selectedSpace)[1];
                    }
                }
            }
            resize();
        } else if (keyStroke.getKeyType() == KeyType.Character) {
            char c = keyStroke.getCharacter();
            if (c == ' ') {
                if (selectedCard == null) {
                    Card card = stock.get(selectedRow).get(selectedColumn);
                    if (card != null) selectedCard = card;
                } else {
                    if (spaces.get().contains(new Integer[] {selectedRow, selectedColumn})) {
                        Integer[] old = findCard(selectedCard);
                        stock.get(old[0]).set(old[1], null);
                        stock.get(selectedRow).set(selectedColumn, selectedCard);
                    }
                }
            } else if (c == '-') {
                selectedCard = null;
            }
        } else if (keyStroke.getKeyType() == KeyType.F12) {
            return Action.RESTART;
        } else if (keyStroke.getKeyType() == KeyType.F10) {
            return Action.NEW_GAME;
        }

        return Action.NONE;
    }

    private Integer[] findCard(Card card) {
        int row = stock.indexOf(stock.stream().filter(l -> l.contains(card)).toList().getFirst());
        int col = stock.get(row).indexOf(card);

        return new Integer[] {row, col};
    }
}
