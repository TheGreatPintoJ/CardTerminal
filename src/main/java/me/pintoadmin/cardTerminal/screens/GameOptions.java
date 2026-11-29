package me.pintoadmin.cardTerminal.screens;

import com.googlecode.lanterna.*;
import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;

public abstract class GameOptions extends CustomScreen {
    private final String name;

    private int W = this.WIDTH.get(), H = this.HEIGHT.get();

    public GameOptions(String name) {
        this.name = name;
    }

    public abstract void setSeed(long seed);

    public abstract void start();

    public String getName() {
        return name;
    }

    protected List<Column> columns = new LinkedList<>();

    protected class Column {
        private int optionY = 1;

        public Column() {
            columns.add(this);
        }

        public void drawStrOption(BooleanSupplier selected, String name, String value, String def) {
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = 2 + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, W / 2 - 2, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(2, optionY + 1, name + ":");
            if (value.isBlank()) g.setForegroundColor(new TextColor.RGB(100, 100, 100));
            Main.drawTextLeft(
                    xOffset + 1, optionY + 1, String.valueOf(value.isBlank() ? def : value));
            if (value.isBlank()) g.setForegroundColor(TextColor.ANSI.WHITE);

            optionY += 3;
        }

        public void drawIntOption(BooleanSupplier selected, String name, int value) {
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = 2 + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, W / 2 - 2, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(2, optionY + 1, name + ":");
            g.setCharacter(xOffset + 1, optionY + 1, '<');
            Main.drawText(Math.abs((xOffset + W) / 4), optionY + 1, String.valueOf(value));
            g.setCharacter(W / 2 - 3, optionY + 1, '>');

            optionY += 3;
        }

        public void drawEnumOption(BooleanSupplier selected, String name, Enum<?> value) {
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = 2 + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, W / 2 - 2, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(2, optionY + 1, name + ":");
            g.setCharacter(xOffset + 1, optionY + 1, '<');
            Main.drawText(Math.abs((xOffset + W) / 4), optionY + 1, String.valueOf(value));
            g.setCharacter(W / 2 - 3, optionY + 1, '>');

            optionY += 3;
        }

        public void drawBoolOption(BooleanSupplier selected, String name, boolean value) {
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            Main.drawRectangle((W / 2) - 6, optionY, W / 2 - 2, optionY + 2);
            Main.drawText((W / 2) - 4, optionY + 1, value ? " X " : "   ");
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(2, optionY + 1, name + ":");

            optionY += 3;
        }

        public void drawButtonOption(BooleanSupplier selected, String name) {
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            Main.drawText(W / 4, optionY, " " + name + " ");
            g.disableModifiers(SGR.REVERSE);

            optionY++;
        }

        public void addOptionY(int offset) {
            optionY += offset;
        }

        public int getOptionY() {
            return optionY;
        }

        public void resetOptionY() {
            optionY = 1;
        }
    }
}
