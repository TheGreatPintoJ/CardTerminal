package me.pintoadmin.cardTerminal;

import static me.pintoadmin.cardTerminal.Main.*;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.function.*;

public abstract class CustomScreen {
    protected final Screen screen = Main.screen;
    protected final TextGraphics g = Main.g;

    protected final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    protected final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    public enum Action {
        NONE,
        BACK_TO_MENU,
        RESTART,
        NEW_GAME,
        NULL
    }

    public abstract void resize();

    public abstract Action handleInput(KeyStroke keyStroke);

    private int cursorX;
    private int cursorY;
    private int cursorPadding;

    protected void setCursor(int x, int y, int padding) {
        cursorX = x;
        cursorY = y;
        cursorPadding = padding;
    }

    protected void moveCursor(int x, int y) {
        cursorX += x;
        cursorY += y;
    }

    protected void cursorText(String text) {
        cursorY += cursorPadding;
        drawText(cursorX, cursorY, text);
        cursorY += cursorPadding;
    }

    public static void refresh(Screen.RefreshType type) throws IOException {
        Screen screen = Main.screen;
        switch (getOS()) {
            case WINDOWS -> screen.refresh(type);
            case MAC -> screen.refresh(Screen.RefreshType.COMPLETE);
            case LINUX -> screen.refresh(Screen.RefreshType.DELTA);
        }
    }

    public static void drawText(int x, int y, String text) {
        TextGraphics g = Main.g;
        x -= (text.length() / 2);
        for (char c : text.toCharArray()) {
            g.setCharacter(x++, y, c);
        }
    }

    public static void drawTextLeft(int x, int y, String text) {
        TextGraphics g = Main.g;
        for (char c : text.toCharArray()) {
            g.setCharacter(x++, y, c);
        }
    }

    public static void drawTextRight(int x, int y, String text) {
        TextGraphics g = Main.g;
        x -= text.length();
        for (char c : text.toCharArray()) {
            g.setCharacter(x++, y, c);
        }
    }

    public static void drawRectangle(int startX, int startY, int endX, int endY) {
        TextGraphics g = Main.g;
        g.drawLine(startX, startY, endX, startY, '─');
        g.drawLine(startX, endY, endX, endY, '─');
        g.drawLine(startX, startY, startX, endY, '│');
        g.drawLine(endX, startY, endX, endY, '│');

        // Switch corner characters to square for windows & mac (curved corner don't display
        // correctly)
        if (getOS() == Main.OS.LINUX) {
            g.setCharacter(startX, startY, '╭');
            g.setCharacter(endX, startY, '╮');
            g.setCharacter(startX, endY, '╰');
            g.setCharacter(endX, endY, '╯');
        } else {
            g.setCharacter(startX, startY, '┌');
            g.setCharacter(endX, startY, '┐');
            g.setCharacter(startX, endY, '└');
            g.setCharacter(endX, endY, '┘');
        }
    }

    public static TextColor dimColor(TextColor color, float factor) {
        // Clamp factor between 0.0 (black) and 1.0 (original)
        factor = Math.max(0f, Math.min(1f, factor));

        int r = Math.round(color.getRed() * factor);
        int g = Math.round(color.getGreen() * factor);
        int b = Math.round(color.getBlue() * factor);

        return new TextColor.RGB(r, g, b);
    }
}
