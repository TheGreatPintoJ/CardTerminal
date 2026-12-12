package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import static me.pintoadmin.cardTerminal.Main.getOS;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import java.io.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;

public class UnoDeck {
    private final TextGraphics g = Main.g;
    protected final List<UnoCard> allCards = new ArrayList<>();
    protected final List<UnoCard> cardsInDeck = new LinkedList<>();
    protected final List<UnoCard> cardsInDiscard = new LinkedList<>();

    private final long SEED;
    protected Random random;
    private long nextShuffleIndex;

    private int deckX;
    private int deckY;
    private int discardX;
    private int discardY;

    public UnoDeck(long SEED) {
        this(SEED, Arrays.stream(UnoCard.Color.values()).toList());
    }

    public UnoDeck(long SEED, List<UnoCard.Color> colors) {
        this.SEED = SEED;
        random = new Random(SEED);
        for (UnoCard.Rank rank : UnoCard.Rank.values()) {
            int mult = -1;
            if (rank == UnoCard.Rank.ZERO) mult = 1;
            else if (rank.isNumber() || rank.isAction()) mult = 2;

            if (rank.isWild()) {
                for (int i = 0; i < 4; i++) {
                    UnoCard card = new UnoCard(rank, UnoCard.Color.NONE);
                    allCards.add(card);
                    cardsInDeck.add(card);
                }
            } else {
                for (UnoCard.Color color :
                        colors.stream().filter(c -> c != UnoCard.Color.NONE).toList()) {
                    for (int i = 0; i < mult; i++) {
                        UnoCard card = new UnoCard(rank, color);
                        allCards.add(card);
                        cardsInDeck.add(card);
                    }
                }
            }
        }
        Collections.shuffle(cardsInDeck, random);
    }

    public UnoCard drawCard() {
        if (cardsInDeck.isEmpty()) return null;
        UnoCard card = cardsInDeck.getFirst();
        if (!cardsInDeck.remove(card)) return drawCard();
        return card;
    }

    public void addTopDeck(UnoCard card) {
        if (cardsInDeck.contains(card)) return;
        cardsInDeck.addFirst(card);
    }

    public void discardCard(UnoCard card) {
        if (cardsInDiscard.contains(card)) return;
        cardsInDiscard.add(card);
        cardsInDeck.remove(card);
    }

    public UnoCard getTopDiscard() {
        if (cardsInDiscard.isEmpty()) return null;
        return cardsInDiscard.getLast();
    }

    public void removeTopDiscard() {
        if (cardsInDiscard.isEmpty()) return;
        cardsInDiscard.removeLast();
    }

    public void clearDiscard() {
        cardsInDiscard.clear();
    }

    public UnoCard getCard(UnoCard.Rank rank, UnoCard.Color color) {
        return getCard(rank, color, 0);
    }

    public UnoCard getCard(UnoCard.Rank rank, UnoCard.Color color, int index) {
        return allCards.stream()
                .filter(
                        c ->
                                c.getRank() == rank
                                        && c.getColor() == color
                                        && c.getDeckNumber() == index)
                .findFirst()
                .orElse(null);
    }

    public void removeCard(UnoCard card) {
        cardsInDeck.remove(card);
    }

    public List<UnoCard> restartAll() {
        List<UnoCard> list = List.copyOf(cardsInDiscard);
        cardsInDeck.addAll(cardsInDiscard);
        cardsInDiscard.clear();
        return list;
    }

    public List<UnoCard> shuffleAll() {
        List<UnoCard> list = List.copyOf(cardsInDiscard);
        cardsInDeck.addAll(cardsInDiscard);
        cardsInDiscard.clear();

        long index = nextShuffleIndex++;
        Collections.shuffle(cardsInDeck, new Random(SEED ^ index));
        return list;
    }

    public List<UnoCard> shuffleAllButLast() {
        List<UnoCard> list = List.copyOf(cardsInDiscard);
        UnoCard topDiscard = cardsInDeck.removeLast();
        cardsInDeck.addAll(cardsInDiscard);
        cardsInDiscard.clear();
        cardsInDiscard.add(topDiscard);

        long index = nextShuffleIndex++;
        Collections.shuffle(cardsInDeck, new Random(SEED ^ index));
        return list;
    }

    public List<UnoCard> shuffleDiscard() {
        long index = nextShuffleIndex++;
        Collections.shuffle(cardsInDiscard, new Random(SEED ^ index));
        return cardsInDiscard;
    }

    private void shuffle() {
        long index = nextShuffleIndex++;
        Collections.shuffle(cardsInDeck, new Random(SEED ^ index));
    }

    public long getNextShuffleIndex() {
        return nextShuffleIndex;
    }

    public void setNextShuffleIndex(long index) {
        nextShuffleIndex = index;
    }

    public List<UnoCard> getAllCards() {
        return allCards;
    }

    public List<UnoCard> getCardsInDeck() {
        return cardsInDeck;
    }

    public void setCardsInDeck(List<UnoCard> cards) {
        cardsInDeck.clear();
        cardsInDeck.addAll(cards);
    }

    public void redrawDeck() {
        drawDeck(deckX, deckY);
    }

    public void drawDeck(int x, int y) {
        deckX = x;
        deckY = y;
        try {
            if (!cardsInDeck.isEmpty()) drawCardBack(x, y);
            else {
                drawCardSpaceFilled(x, y);
                g.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
                g.setCharacter(x + 4, y + 3, '⇄');
            }
        } catch (IOException e) {
            System.err.println("Could not draw deck: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void redrawDiscard() {
        drawDiscard(discardX, discardY);
    }

    public void drawDiscard(int x, int y) {
        discardX = x;
        discardY = y;
        try {
            try {
                UnoCard topCard = cardsInDiscard.getLast();
                topCard.draw(x, y, true);
            } catch (NoSuchElementException _) {
                drawCardSpaceFilled(x, y);
            }
        } catch (IOException e) {
            System.err.println("Could not draw discard: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void drawCardBack(int x, int y) throws IOException {
        UnoCard.drawCardBack(x, y, TextColor.ANSI.WHITE);
    }

    private void drawCardSpaceFilled(int x, int y) throws IOException {
        for (int xi = 1; xi < 8; xi++) {
            for (int yi = 1; yi < 6; yi++) {
                g.setBackgroundColor(Main.BLACK);
                g.setForegroundColor(TextColor.ANSI.WHITE);
                g.setCharacter(x + xi, y + yi, ' ');
            }
        }

        g.setBackgroundColor(Main.BLACK);
        g.setForegroundColor(new TextColor.RGB(50, 50, 50));

        g.drawLine(x + 1, y, x + 7, y, '─');
        g.drawLine(x + 1, y + 6, x + 7, y + 6, '─');
        g.drawLine(x, y + 1, x, y + 5, '│');
        g.drawLine(x + 8, y + 1, x + 8, y + 5, '│');

        // Switch corner characters to square for windows (curved corner don't display correctly)
        if (getOS() != Main.OS.WINDOWS) {
            g.setCharacter(x, y, '╭');
            g.setCharacter(x + 8, y, '╮');
            g.setCharacter(x, y + 6, '╰');
            g.setCharacter(x + 8, y + 6, '╯');
        } else {
            g.setCharacter(x, y, '┌');
            g.setCharacter(x + 8, y, '┐');
            g.setCharacter(x, y + 6, '└');
            g.setCharacter(x + 8, y + 6, '┘');
        }
    }
}
