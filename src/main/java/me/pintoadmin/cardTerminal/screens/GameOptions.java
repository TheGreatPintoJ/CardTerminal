package me.pintoadmin.cardTerminal.screens;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import java.awt.*;
import java.util.*;
import java.util.List;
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

    protected static List<Column> columns = new LinkedList<>();

    protected void reset() {
        columns.clear();
    }

    protected class Column {
        private int optionY = 1;
        private final IntSupplier index = () -> columns.indexOf(this);
        private final IntSupplier startX = () -> W * index.getAsInt() / columns.size() + 2;
        private final IntSupplier endX = () -> (W * (index.getAsInt() + 1)) / columns.size() - 2;

        private final LinkedList<Record> entries = new LinkedList<>();

        public Column() {
            columns.add(this);
        }

        public void draw() {
            Consumer<Integer> increment = (i) -> optionY += i;
            for (Record entry : entries) {
                if (entry instanceof StringOption o) {
                    o.draw(increment, startX.getAsInt(), optionY, endX.getAsInt());
                } else if (entry instanceof IntegerOption o) {
                    o.draw(increment, startX.getAsInt(), optionY, endX.getAsInt());
                } else if (entry instanceof EnumOption o) {
                    o.draw(
                            increment,
                            index.getAsInt(),
                            startX.getAsInt(),
                            optionY,
                            endX.getAsInt());
                } else if (entry instanceof BoolOption o) {
                    o.draw(increment, startX.getAsInt(), optionY, endX.getAsInt());
                } else if (entry instanceof ButtonOption o) {
                    o.draw(increment, index.getAsInt(), optionY);
                } else if (entry instanceof Increment i) {
                    i.run(increment);
                }
            }
        }

        public void add(Record entry) {
            entries.add(entry);
        }

        public record StringOption(
                BooleanSupplier selected, String name, String value, String def) {
            private static final TextGraphics g = Main.g;

            public void draw(Consumer<Integer> increment, int startX, int startY, int endX) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                Main.drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                Main.drawTextLeft(startX, startY + 1, name + ":");
                if (value.isBlank()) g.setForegroundColor(new TextColor.RGB(100, 100, 100));
                Main.drawTextLeft(
                        xOffset + 1, startY + 1, String.valueOf(value.isBlank() ? def : value));
                if (value.isBlank()) g.setForegroundColor(TextColor.ANSI.WHITE);

                increment.accept(3);
            }
        }

        public record IntegerOption(BooleanSupplier selected, String name, int value) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(Consumer<Integer> increment, int startX, int startY, int endX) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                Main.drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                Main.drawTextLeft(startX, startY + 1, name + ":");
                g.setCharacter(xOffset + 1, startY + 1, '<');
                Main.drawText(Math.abs((xOffset + W) / 4), startY + 1, String.valueOf(value));
                g.setCharacter(endX - 1, startY + 1, '>');

                increment.accept(3);
            }
        }

        public record EnumOption(BooleanSupplier selected, String name, Enum<?> value) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(
                    Consumer<Integer> increment, int index, int startX, int startY, int endX) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                Main.drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                Main.drawTextLeft(startX, startY + 1, name + ":");
                g.setCharacter(xOffset + 1, startY + 1, '<');
                Main.drawText(
                        W / columns.size() / 2 + (index * (W / columns.size())),
                        startY + 1,
                        String.valueOf(value));
                g.setCharacter(endX - 1, startY + 1, '>');

                increment.accept(3);
            }
        }

        public record BoolOption(BooleanSupplier selected, String name, boolean value) {
            private static final TextGraphics g = Main.g;

            public void draw(Consumer<Integer> increment, int startX, int startY, int endX) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                Main.drawRectangle(endX - 4, startY, endX, startY + 2);
                Main.drawText(endX - 2, startY + 1, value ? " X " : "   ");
                g.disableModifiers(SGR.REVERSE);
                Main.drawTextLeft(startX, startY + 1, name + ":");

                increment.accept(3);
            }
        }

        public record ButtonOption(BooleanSupplier selected, String name) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(Consumer<Integer> increment, int index, int startY) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                Main.drawText(
                        W / columns.size() / 2 + (index * (W / columns.size())),
                        startY,
                        " " + name + " ");
                g.disableModifiers(SGR.REVERSE);

                increment.accept(3);
            }
        }

        public record Increment(int amount) {
            public void run(Consumer<Integer> increment) {
                increment.accept(amount);
            }
        }

        public void addOptionY(int offset) {
            optionY += offset;
        }

        public int getOptionY() {
            return optionY;
        }
    }
}
