package me.pintoadmin.cardTerminal.screens;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;

public abstract class GameOptions extends CustomScreen {
    private final String name;

    protected final int W = this.WIDTH.get(), H = this.HEIGHT.get();

    public GameOptions(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    protected static List<Column> columns = new LinkedList<>();

    protected void reset() {
        columns.clear();
    }

    protected void mainBorder(String title) {
        g.disableModifiers(SGR.REVERSE);
        drawRectangle(0, 0, W - 1, H - 1);
        drawText(W / 2, 0, " " + title + " ");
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
            final int index = columns.indexOf(this);
            final int startX = W * index / columns.size() + 2;
            final int endX = (W * (index + 1)) / columns.size() - 2;
            final int middleX = W / columns.size() / 2 + (index * (W / columns.size()));

            Consumer<Integer> increment = (i) -> optionY += i;
            boolean containerActive = false;
            int containerStart = optionY;
            String containerName = "";
            int idx = 0;
            for (Record entry : entries) {
                boolean tooLong = optionY + idx + 4 >= H - 2;
                if (entry instanceof StringOption o) {
                    o.draw(containerActive, increment, startX, optionY, endX);
                } else if (entry instanceof IntegerOption o) {
                    o.draw(containerActive, increment, startX, optionY, endX);
                } else if (entry instanceof EnumOption o) {
                    o.draw(containerActive, increment, index, startX, optionY, endX);
                } else if (entry instanceof BoolOption o) {
                    o.draw(containerActive, increment, startX, optionY, endX);
                } else if (entry instanceof ButtonOption o) {
                    o.draw(index, optionY);
                } else if (entry instanceof Increment i) {
                    i.run(increment);
                } else if (entry instanceof StartContainer(String title)) {
                    if (!containerActive) {
                        containerActive = true;
                        containerStart = optionY;
                        containerName = title;
                        increment.accept(1);
                    }
                } else if (entry instanceof EndContainer || tooLong) {
                    if (containerActive) {
                        containerActive = false;
                        drawRectangle(startX, containerStart, endX, (tooLong ? H - 2 : optionY));
                        if (!containerName.isBlank())
                            drawText(middleX, containerStart, " " + containerName + " ");
                        increment.accept(1);
                    }
                    if (tooLong) {
                        drawText(middleX, optionY - 1, " ● ● ● ");
                        break;
                    }
                } else if (entry instanceof StringMapInfo i) {
                    i.draw(containerActive, increment, index, startX, optionY, endX);
                }
                idx++;
            }
        }

        public void add(Record entry) {
            entries.add(entry);
        }

        public record StringOption(
                BooleanSupplier selected, String name, String value, String def) {
            private static final TextGraphics g = Main.g;

            public void draw(
                    boolean container,
                    Consumer<Integer> increment,
                    int startX,
                    int startY,
                    int endX) {
                startX += (container ? 1 : 0);
                endX += (container ? -1 : 0);
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                drawTextLeft(startX, startY + 1, name + ":");
                if (value.isBlank()) g.setForegroundColor(new TextColor.RGB(100, 100, 100));
                drawTextLeft(
                        xOffset + 1, startY + 1, String.valueOf(value.isBlank() ? def : value));
                if (value.isBlank()) g.setForegroundColor(TextColor.ANSI.WHITE);

                increment.accept(3);
            }
        }

        public record IntegerOption(BooleanSupplier selected, String name, int value) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(
                    boolean container,
                    Consumer<Integer> increment,
                    int startX,
                    int startY,
                    int endX) {
                startX += (container ? 1 : 0);
                endX += (container ? -1 : 0);
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                drawTextLeft(startX, startY + 1, name + ":");
                g.setCharacter(xOffset + 1, startY + 1, '<');
                drawText(Math.abs((xOffset + W) / 4), startY + 1, String.valueOf(value));
                g.setCharacter(endX - 1, startY + 1, '>');

                increment.accept(3);
            }
        }

        public record EnumOption(BooleanSupplier selected, String name, Enum<?> value) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(
                    boolean container,
                    Consumer<Integer> increment,
                    int index,
                    int startX,
                    int startY,
                    int endX) {
                startX += (container ? 1 : 0);
                endX += (container ? -1 : 0);
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                int xOffset = startX + name.length() + 2;
                drawRectangle(xOffset, startY, endX, startY + 2);
                g.disableModifiers(SGR.REVERSE);
                drawTextLeft(startX, startY + 1, name + ":");
                g.setCharacter(xOffset + 1, startY + 1, '<');
                drawText(
                        W / columns.size() / 2 + (index * (W / columns.size())),
                        startY + 1,
                        String.valueOf(value));
                g.setCharacter(endX - 1, startY + 1, '>');

                increment.accept(3);
            }
        }

        public record BoolOption(BooleanSupplier selected, String name, boolean value) {
            private static final TextGraphics g = Main.g;

            public void draw(
                    boolean container,
                    Consumer<Integer> increment,
                    int startX,
                    int startY,
                    int endX) {
                startX += (container ? 1 : 0);
                endX += (container ? -1 : 0);
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                drawRectangle(endX - 4, startY, endX, startY + 2);
                drawText(endX - 2, startY + 1, value ? " X " : "   ");
                g.disableModifiers(SGR.REVERSE);
                drawTextLeft(startX, startY + 1, name + ":");

                increment.accept(3);
            }
        }

        public record ButtonOption(int yOffset, BooleanSupplier selected, String name) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(int index, int startY) {
                if (selected.getAsBoolean()) g.enableModifiers(SGR.REVERSE);
                drawText(
                        W / columns.size() / 2 + (index * (W / columns.size())),
                        startY + yOffset,
                        " " + name + " ");
                g.disableModifiers(SGR.REVERSE);
            }
        }

        private record StartContainer(String title) {}

        private record EndContainer() {}

        public record StringMapInfo(String title, Map<String, String> stringMap) {
            private static final TextGraphics g = Main.g;
            private static final int W = g.getSize().getColumns();

            public void draw(
                    boolean container,
                    Consumer<Integer> increment,
                    int index,
                    int startX,
                    int y,
                    int endX) {
                startX += (container ? 1 : 0);
                endX += (container ? -1 : 0);
                drawRectangle(startX, y, endX, y + stringMap.size() + 1);
                drawText(
                        W / columns.size() / 2 + (index * (W / columns.size())),
                        y,
                        " " + title + " ");
                y++;
                for (Map.Entry<String, String> entry : stringMap.entrySet()) {
                    String k = entry.getKey();
                    String v = entry.getValue();

                    drawTextLeft(startX + 2, y, k);
                    drawTextRight(endX - 1, y, v);

                    y++;
                }

                increment.accept(stringMap.size() + 2);
            }
        }

        private record Increment(int amount) {
            public void run(Consumer<Integer> increment) {
                increment.accept(amount);
            }

            public int get() {
                return amount;
            }
        }

        public void startContainer(String title) {
            add(new StartContainer(title));
        }

        public void endContainer() {
            add(new EndContainer());
        }

        public void increment(int amount) {
            add(new Increment(amount));
        }

        public int getOptionY() {
            return optionY;
        }

        public int getTotalSize() {
            AtomicInteger res = new AtomicInteger();
            Consumer<Integer> increment = res::addAndGet;
            boolean containerActive = false;
            for (Record entry : entries) {
                if (entry instanceof StringOption) {
                    res.addAndGet(3);
                } else if (entry instanceof IntegerOption) {
                    res.addAndGet(3);
                } else if (entry instanceof EnumOption) {
                    res.addAndGet(3);
                } else if (entry instanceof BoolOption) {
                    res.addAndGet(3);
                } else if (entry instanceof ButtonOption) {
                    res.addAndGet(1);
                } else if (entry instanceof Increment i) {
                    res.addAndGet(i.get());
                } else if (entry instanceof StartContainer) {
                    if (!containerActive) {
                        containerActive = true;
                        increment.accept(1);
                    }
                } else if (entry instanceof EndContainer) {
                    if (containerActive) {
                        containerActive = false;
                        res.addAndGet(1);
                    }
                } else if (entry instanceof StringMapInfo o) {
                    res.addAndGet(o.stringMap.size());
                }
            }

            return res.get();
        }
    }
}
