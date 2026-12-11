package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import static me.pintoadmin.cardTerminal.Main.BLACK;
import static me.pintoadmin.cardTerminal.Main.getOS;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import java.io.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;

public class UnoCard {
    private final TextGraphics g = Main.g;

    private final UUID uuid;
    private int deckNumber;
    private final Rank rank;
    private Color color;

    private boolean faceup = false;

    private int x;
    private int y;

    public static int width = 9;
    public static int height = 7;

    public enum Color {
        RED,
        GREEN,
        BLUE,
        YELLOW,
        NONE;

        public TextColor toTextColor() {
            return switch (this) {
                case RED -> TextColor.ANSI.RED;
                case GREEN -> TextColor.ANSI.GREEN;
                case BLUE -> TextColor.ANSI.BLUE;
                case YELLOW -> new TextColor.RGB(170, 170, 0);
                case NONE -> TextColor.ANSI.WHITE;
            };
        }
    }

    public enum Rank {
        ZERO,
        ONE,
        TWO,
        THREE,
        FOUR,
        FIVE,
        SIX,
        SEVEN,
        EIGHT,
        NINE,
        SKIP,
        REVERSE,
        WILD,
        PLUS_TWO,
        WILD_PLUS_FOUR;

        public String toChars() {
            return switch (this) {
                case ZERO -> "0";
                case ONE -> "1";
                case TWO -> "2";
                case THREE -> "3";
                case FOUR -> "4";
                case FIVE -> "5";
                case SIX -> "6";
                case SEVEN -> "7";
                case EIGHT -> "8";
                case NINE -> "9";
                case SKIP -> "⊘";
                case REVERSE -> "⟲";
                case WILD -> "W";
                case PLUS_TWO -> "+2";
                case WILD_PLUS_FOUR -> "+4";
            };
        }

        public boolean isNumber() {
            return this.ordinal() < 10;
        }

        public boolean isAction() {
            return this.ordinal() >= 10;
        }

        public boolean isWild() {
            return this == WILD || this == WILD_PLUS_FOUR;
        }
    }

    public UnoCard(Rank rank, Color color) {
        uuid = UUID.randomUUID();
        this.rank = rank;
        this.color = color;
    }

    public void redraw() {
        draw(x, y, faceup);
    }

    public void draw(int x, int y) {
        draw(x, y, faceup);
    }

    public void clear() {
        g.setBackgroundColor(BLACK);
        g.setForegroundColor(color.toTextColor());
        for (int xi = 0; xi < 9; xi++) {
            for (int yi = 0; yi < 7; yi++) {
                g.setCharacter(x + xi, y + yi, ' ');
            }
        }
    }

    public void draw(int x, int y, boolean faceup) {
        try {
            this.x = x;
            this.y = y;
            this.faceup = faceup;

            if (faceup) drawCard(x, y);
            else drawCardBack(x, y);
        } catch (IOException e) {
            System.err.println("Could not draw card " + uuid + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void drawCard(int x, int y) throws IOException {
        g.setBackgroundColor(BLACK);
        g.setForegroundColor(color.toTextColor());

        g.fillRectangle(new TerminalPosition(x, y), new TerminalSize(9, 6), ' ');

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

        g.enableModifiers(SGR.BOLD);
        // Draw card rank
        if (rank.toChars().length() == 1) {
            g.setCharacter(x + 1, y + 1, rank.toChars().charAt(0));
            g.setCharacter(x + 7, y + 5, rank.toChars().charAt(0));
        } else {
            g.setCharacter(x + 1, y + 1, rank.toChars().charAt(0));
            g.setCharacter(x + 2, y + 1, rank.toChars().charAt(1));
            g.setCharacter(x + 6, y + 5, rank.toChars().charAt(0));
            g.setCharacter(x + 7, y + 5, rank.toChars().charAt(1));
        }
        g.disableModifiers(SGR.BOLD);
        g.setForegroundColor(color.toTextColor());
    }

    private void drawCardBack(int x, int y) throws IOException {
        drawCardBack(x, y, TextColor.ANSI.WHITE);
    }

    public static void drawCardBack(int x, int y, TextColor color) {
        Main.g.setBackgroundColor(BLACK);
        Main.g.setForegroundColor(color);

        Main.g.drawLine(x + 1, y, x + 7, y, '─');
        Main.g.drawLine(x + 1, y + 6, x + 7, y + 6, '─');
        Main.g.drawLine(x, y + 1, x, y + 5, '│');
        Main.g.drawLine(x + 8, y + 1, x + 8, y + 5, '│');

        // Switch corner characters to square for windows (curved corner don't display correctly)
        if (getOS() != Main.OS.WINDOWS) {
            Main.g.setCharacter(x, y, '╭');
            Main.g.setCharacter(x + 8, y, '╮');
            Main.g.setCharacter(x, y + 6, '╰');
            Main.g.setCharacter(x + 8, y + 6, '╯');
        } else {
            Main.g.setCharacter(x, y, '┌');
            Main.g.setCharacter(x + 8, y, '┐');
            Main.g.setCharacter(x, y + 6, '└');
            Main.g.setCharacter(x + 8, y + 6, '┘');
        }

        for (int xi = 1; xi < 8; xi++) {
            for (int yi = 1; yi < 6; yi++) {
                Main.g.setCharacter(x + xi, y + yi, '█');
            }
        }
    }

    public void flip(boolean faceup) {
        setFlipped(faceup);
        draw(x, y, faceup);
    }

    public void flip() {
        faceup = !faceup;
        draw(x, y, faceup);
    }

    public void setFlipped(boolean faceup) {
        if (this.faceup != faceup) {
            this.faceup = !this.faceup;
        }
    }

    public void setWildColor(Color color) {
        if (!getRank().isWild()) return;
        this.color = color;
    }

    public Rank getRank() {
        return rank;
    }

    public Color getColor() {
        return color;
    }

    public int getDeckNumber() {
        return deckNumber;
    }

    public boolean isFaceup() {
        return faceup;
    }
}
