package me.pintoadmin.cardTerminal.games.gaps;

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
import me.pintoadmin.cardTerminal.games.solitaire.*;

class Gaps extends Game {
    private final long SEED;

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    protected final Timeline animations = new Timeline("Gaps animations");

    protected final Deck deck;
    protected final LinkedList<LinkedList<Card>> stock = new LinkedList<>(); // 2d, row:column:card
    protected final Supplier<List<Integer[]>> spaces =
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
    private boolean error = false;
    private boolean errorAnim = false;
    protected boolean redealAnim = false;

    private int redeals = 0;
    private final int maxRedeals = 2;

    public Gaps() {
        this(new Random().nextLong());
    }

    public Gaps(long SEED) {
        this.SEED = SEED;
        System.out.println("Game seed: " + SEED);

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

    private synchronized void drawGame() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);

        int W = WIDTH.get(), H = HEIGHT.get();

        int offsetX = (W / 2) - (Card.width * 7);
        int offsetY = (H / 2) - (Card.height * 2);

        for (LinkedList<Card> row : stock) {
            int ri = stock.indexOf(row);
            int ci = 0;
            for (Card card : row) {
                if (card != null) {
                    if (!redealAnim)
                        if (card == selectedCard)
                            card.setTextColor(error ? TextColor.ANSI.RED : TextColor.ANSI.GREEN);
                        else if (ri == selectedRow && ci == selectedColumn)
                            card.setTextColor(error ? TextColor.ANSI.RED : TextColor.ANSI.YELLOW);
                        else card.setTextColor(TextColor.ANSI.WHITE);
                    card.draw(offsetX + Card.width * ci, offsetY + Card.height * ri, true);
                } else {
                    int finalCi = ci;
                    boolean crossed =
                            getCrossedSpaces().stream()
                                    .anyMatch(i -> i[0] == ri && i[1] == finalCi);
                    if (ri == selectedRow && ci == selectedColumn || error)
                        Card.drawCardSpace(
                                offsetX + Card.width * ci,
                                offsetY + Card.height * ri,
                                crossed || error ? TextColor.ANSI.RED : TextColor.ANSI.CYAN);
                    else Card.drawCardSpace(offsetX + Card.width * ci, offsetY + Card.height * ri);
                    if (crossed)
                        g.setCharacter(
                                offsetX + (Card.width * ci) + (Card.width / 2),
                                offsetY + (Card.height * ri) + (Card.height / 2),
                                'X');
                }
                ci++;
            }
        }

        g.setForegroundColor(TextColor.ANSI.WHITE);
        Main.drawText(
                W / 2, (H / 2) + (Card.height * 2) + 1, "Redeals left: " + (maxRedeals - redeals));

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
        } else if (keyStroke.getKeyType().name().contains("Arrow") && !errorAnim) {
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
        } else if (keyStroke.getKeyType() == KeyType.Character) {
            char c = keyStroke.getCharacter();
            if (c == ' ' && !errorAnim) {
                if (selectedCard == null) {
                    Card card = stock.get(selectedRow).get(selectedColumn);
                    if (card != null) selectedCard = card;
                    if (getCrossedSpaces().size() >= 4) {
                        errorBlink();
                    }
                } else {
                    List<Integer[]> space =
                            spaces.get().stream()
                                    .filter(i -> i[0] == selectedRow && i[1] == selectedColumn)
                                    .toList();
                    if (!space.isEmpty()) {
                        GapsMove move =
                                new GapsMove(
                                        this,
                                        GapsMove.Type.MOVE,
                                        selectedCard,
                                        findCard(selectedCard),
                                        space.getFirst());
                        move.execute();
                        moves.add(move);
                        movesUndone.clear();
                        selectedCard = null;
                    }
                }
            } else if (c == '`') {
                if (redeals < maxRedeals) {
                    GapsMove move = new GapsMove(this, GapsMove.Type.REDEAL, null, null, null);
                    move.execute();
                    moves.add(move);
                    movesUndone.clear();
                    selectedCard = null;
                    redeals++;
                } else errorBlink();
            } else if (c == '-') {
                selectedCard = null;
            } else if (c == '[') {
                if (moves.isEmpty()) return Action.NONE;
                GapsMove move = moves.getLast();
                movesUndone.add(move);
                moves.remove(move);
                move.undo();
                if (move.getType() == GapsMove.Type.REDEAL) redeals--;
            } else if (c == ']') {
                if (movesUndone.isEmpty()) return Action.NONE;
                GapsMove move = movesUndone.getLast();
                moves.add(move);
                movesUndone.remove(move);
                move.execute();
                if (move.getType() == GapsMove.Type.REDEAL) redeals++;
            }
        } else if (keyStroke.getKeyType() == KeyType.F12) {
            return Action.RESTART;
        } else if (keyStroke.getKeyType() == KeyType.F10) {
            return Action.NEW_GAME;
        }
        resize();

        if (checkWin()) Main.getInstance().setCurrentScreen(new GapsWin(this));

        return Action.NONE;
    }

    private boolean checkWin() {
        int[] kept = new int[stock.size()];
        List<Card> pool = new ArrayList<>();
        int ri = 0;
        for (LinkedList<Card> row : stock) {
            int keep = 1; // column 0 is always the ace
            while (keep < row.size() && inSequence(row.get(keep - 1), row.get(keep))) keep++;
            for (int i = keep; i < row.size(); i++) pool.add(row.get(i));
            kept[ri++] = keep;
        }

        return kept[0] == 13 && kept[1] == 13 && kept[2] == 13 && kept[3] == 13;
    }

    private void errorBlink() {
        animations
                .sequence()
                .then(() -> selectedCard = null)
                .then(() -> errorAnim = true)
                .frames(
                        4,
                        250,
                        f -> {
                            error = f % 2 == 0;
                            resize();
                        })
                .then(
                        () -> {
                            errorAnim = false;
                            error = false;
                            resize();
                        })
                .start();
    }

    private List<Integer[]> getCrossedSpaces() {
        List<Integer[]> finalList = new ArrayList<>();
        for (Integer[] arr : spaces.get()) {
            Card beforeCard = arr[1] > 0 ? stock.get(arr[0]).get(arr[1] - 1) : null;
            boolean crossed =
                    beforeCard == null
                            || (beforeCard.getRank() == Card.Rank.KING
                                    || (selectedCard != null
                                            && (beforeCard.getRank().toInt()
                                                            != selectedCard.getRank().toInt() - 1
                                                    || beforeCard.getSuit()
                                                            != selectedCard.getSuit())));
            if (crossed) finalList.add(arr);
        }
        return finalList;
    }

    private Integer[] findCard(Card card) {
        int row = stock.indexOf(stock.stream().filter(l -> l.contains(card)).toList().getFirst());
        int col = stock.get(row).indexOf(card);

        return new Integer[] {row, col};
    }

    public static boolean inSequence(Card before, Card card) {
        return before != null
                && card != null
                && card.getSuit() == before.getSuit()
                && card.getRank().toInt() == before.getRank().toInt() + 1;
    }

    public Stats newStats() {
        return new Stats();
    }

    public class Stats {
        public final String seed = String.valueOf(Gaps.this.SEED);
        public final int moves = Gaps.this.moves.size();
        public final int redeals = Gaps.this.redeals;
        public final long elapsed = Gaps.this.time.get();
        public final String time =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-yyyy, hh:mm:ss a"));
    }
}
