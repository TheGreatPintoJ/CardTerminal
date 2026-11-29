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

    protected void reset() {
        columns.clear();
    }

    protected class Column {
        private int optionY = 1;
        private final IntSupplier index = () -> columns.indexOf(this);
        private final IntSupplier startX = () -> W * index.getAsInt() / columns.size() + 2;
        private final IntSupplier endX = () -> (W * (index.getAsInt() + 1)) / columns.size() - 2;

        public Column() {
            columns.add(this);
        }

        public void drawStrOption(BooleanSupplier selected, String name, String value, String def) {
            int startX = this.startX.getAsInt(), endX = this.endX.getAsInt();
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = startX + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, endX, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(startX, optionY + 1, name + ":");
            if (value.isBlank()) g.setForegroundColor(new TextColor.RGB(100, 100, 100));
            Main.drawTextLeft(
                    xOffset + 1, optionY + 1, String.valueOf(value.isBlank() ? def : value));
            if (value.isBlank()) g.setForegroundColor(TextColor.ANSI.WHITE);

            optionY += 3;
        }

        public void drawIntOption(BooleanSupplier selected, String name, int value) {
            int startX = this.startX.getAsInt(), endX = this.endX.getAsInt();
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = startX + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, endX, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(startX, optionY + 1, name + ":");
            g.setCharacter(xOffset + 1, optionY + 1, '<');
            Main.drawText(Math.abs((xOffset + W) / 4), optionY + 1, String.valueOf(value));
            g.setCharacter(endX - 1, optionY + 1, '>');

            optionY += 3;
        }

        public void drawEnumOption(BooleanSupplier selected, String name, Enum<?> value) {
            int index = this.index.getAsInt(),
                    startX = this.startX.getAsInt(),
                    endX = this.endX.getAsInt();
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            int xOffset = startX + name.length() + 2;
            Main.drawRectangle(xOffset, optionY, endX, optionY + 2);
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(startX, optionY + 1, name + ":");
            g.setCharacter(xOffset + 1, optionY + 1, '<');
            Main.drawText(
                    W / columns.size() / 2 + (index * (W / columns.size())),
                    optionY + 1,
                    String.valueOf(value));
            g.setCharacter(endX - 1, optionY + 1, '>');

            optionY += 3;
        }

        public void drawBoolOption(BooleanSupplier selected, String name, boolean value) {
            int startX = this.startX.getAsInt(), endX = this.endX.getAsInt();
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            Main.drawRectangle(endX - 4, optionY, endX, optionY + 2);
            Main.drawText(endX - 2, optionY + 1, value ? " X " : "   ");
            g.disableModifiers(SGR.REVERSE);
            Main.drawTextLeft(startX, optionY + 1, name + ":");

            optionY += 3;
        }

        public void drawButtonOption(BooleanSupplier selected, String name) {
            int index = this.index.getAsInt();
            if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
            Main.drawText(
                    W / columns.size() / 2 + (index * (W / columns.size())),
                    optionY,
                    " " + name + " ");
            g.disableModifiers(SGR.REVERSE);

            optionY++;
        }

        public void addOptionY(int offset) {
            optionY += offset;
        }

        public int getOptionY() {
            return optionY;
        }
    }
}
