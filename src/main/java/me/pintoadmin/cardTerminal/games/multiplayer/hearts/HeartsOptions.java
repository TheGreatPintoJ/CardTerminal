package me.pintoadmin.cardTerminal.games.multiplayer.hearts;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.screens.*;

public class HeartsOptions extends GameOptions {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private long suggestedSeed = new Random().nextLong();
    private String SEED = "";
    private int endingPoints = 100;
    private int hostPort = 51337;
    private String host = "";
    private int joinPort = 51337;

    private final Supplier<Integer> W = () -> g.getSize().getColumns();
    private final Supplier<Integer> H = () -> g.getSize().getRows();

    private Option selectedOption = Option.SEED;

    private final LinkedHashMap<String, String> keybinds =
            new LinkedHashMap<>() {
                {
                    put("Move cursor", "◀ ▲ ▼ ▶");
                    put("Select/Deselect Card (play card)", "Space");
                    put("Pass selected cards", "Enter");
                    put("Show scores", "Tab");
                    put("Leave/End", "Escape (x3)");
                }
            };

    private enum Option {
        SEED,
        ENDPOINTS,
        HOST_PORT,
        PLAY_HOST,
        HOST,
        JOIN_PORT,
        PLAY_JOIN
    }

    public HeartsOptions(String name) {
        super(name);
    }

    @Override
    public void setSeed(long seed) {
        SEED = String.valueOf(seed);
    }

    private void build() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);
        g.enableModifiers(SGR.BOLD);

        int W = this.W.get(), H = this.H.get();

        Main.drawRectangle(0, 0, W - 1, H - 1);
        Main.drawText(W / 2, 0, " " + getName() + " ");

        reset();
        Column col = new Column();
        Column col2 = new Column();

        col.add(new Column.Increment(1));
        col.add(
                new Column.StringOption(
                        () -> selectedOption == Option.SEED,
                        "SEED",
                        SEED,
                        String.valueOf(suggestedSeed)));
        col.add(
                new Column.IntegerOption(
                        () -> selectedOption == Option.ENDPOINTS, "ENDING POINTS", endingPoints));
        col.add(
                new Column.IntegerOption(
                        () -> selectedOption == Option.HOST_PORT, "PORT", hostPort));
        //        Main.drawRectangle(1, 1, W / 2 - 1, col.getOptionY());

        col.add(new Column.ButtonOption(() -> selectedOption == Option.PLAY_HOST, "Host"));

        col.add(new Column.Increment(1));
        //        int blockStart = col.getOptionY();
        col.add(new Column.StringOption(() -> selectedOption == Option.HOST, "HOST", host, ""));
        col.add(
                new Column.IntegerOption(
                        () -> selectedOption == Option.JOIN_PORT, "PORT", joinPort));
        //        Main.drawRectangle(1, blockStart, W / 2 - 1, col.getOptionY());

        col.add(new Column.ButtonOption(() -> selectedOption == Option.PLAY_JOIN, "Join"));
        col.draw();

        {
            int startY = 2;
            for (Map.Entry<String, String> entry : keybinds.entrySet()) {
                String k = entry.getKey();
                String v = entry.getValue();

                Main.drawTextLeft(W / 2 + 1, startY, k);
                Main.drawTextRight(W - 2, startY, v);

                startY++;
            }
            Main.drawRectangle(W / 2, 1, W - 2, startY);
            Main.drawText(3 * W / 4, 1, " Keybinds ");

            startY++;
            int rectStart = startY++;

            Main.drawTextLeft(W / 2 + 1, startY, "Average Time");
            Main.drawTextRight(
                    W - 2,
                    startY++,
                    String.valueOf(StatsManager.getAverageLong("elapsed", "hearts") / 1000.0));

            Main.drawTextLeft(W / 2 + 1, startY, "Average Score");
            Main.drawTextRight(
                    W - 2, startY++, String.valueOf(StatsManager.getAverageInt("score", "hearts")));

            Main.drawTextLeft(W / 2 + 1, startY, "Average Deals");
            Main.drawTextRight(
                    W - 2, startY++, String.valueOf(StatsManager.getAverageInt("deals", "hearts")));

            Main.drawTextLeft(W / 2 + 1, startY, "Win Percentage");
            List<Map<String, Object>> games = StatsManager.getGames("hearts");
            List<Map<String, Object>> filtered =
                    games.stream().filter(m -> m.get("winner") == m.get("player")).toList();
            double winPercent =
                    ((int) (((double) filtered.size() / (double) games.size()) * 1000) / 10d);
            Main.drawTextRight(W - 2, startY++, winPercent + "%");

            Main.drawRectangle(W / 2, rectStart, W - 2, startY++);
            Main.drawText(3 * W / 4, rectStart, " Statistics ");

            Main.drawRectangle(W / 2, startY, W - 2, H - 2);
            Main.drawText(3 * W / 4, startY, " History ");
            int i = 1;
            for (Map<String, Object> map : StatsManager.getGames("hearts").reversed()) {
                if (startY + i + 6 >= H - 2) {
                    Main.drawText(3 * W / 4, startY + i, "● ● ●");
                    break;
                }

                String seed = map.get("seed").toString();
                int score = Integer.parseInt(map.get("score").toString());
                long elapsed = Long.parseLong(map.get("elapsed").toString());
                int deals = Integer.parseInt(map.get("deals").toString());
                boolean remote = Boolean.parseBoolean(map.get("remote").toString());

                Main.drawRectangle(W / 2 + 1, startY + i, W - 3, startY + i + 6);
                Main.drawText(3 * W / 4, startY + i, map.get("time").toString());

                Main.drawTextLeft(W / 2 + 2, startY + i + 1, "Seed: " + seed);
                Main.drawTextLeft(W / 2 + 2, startY + i + 2, "Score: " + score);
                Main.drawTextLeft(W / 2 + 2, startY + i + 3, "Time: " + (elapsed / 1000.0));
                Main.drawTextLeft(W / 2 + 2, startY + i + 4, "Deals: " + deals);
                Main.drawTextLeft(W / 2 + 2, startY + i + 5, "Remote: " + remote);

                i += 7;
            }
        }

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    @Override
    public void start() {}

    private void host() {
        Main.getInstance()
                .setCurrentScreen(
                        !SEED.isEmpty()
                                ? new HeartsLocal(
                                        Long.parseLong(SEED.substring(0, 18)), endingPoints)
                                : new HeartsLocal(endingPoints));
    }

    private void join() {
        Main.getInstance().setCurrentScreen(new HeartsRemote(host, joinPort));
    }

    @Override
    public void resize() {
        try {
            build();
        } catch (IOException e) {
            System.err.println("Could not draw spider options screen: " + e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        try {
            if (keyStroke.getKeyType() == KeyType.Escape) {
                return Action.BACK_TO_MENU;
            } else if (keyStroke.getKeyType().name().contains("Arrow")) {
                List<Option> optionValues = Arrays.stream(Option.values()).toList();
                switch (keyStroke.getKeyType()) {
                    case ArrowUp:
                        selectedOption =
                                optionValues.get(
                                        Math.clamp(
                                                optionValues.indexOf(selectedOption) - 1,
                                                0,
                                                optionValues.size() - 1));
                        break;
                    case ArrowDown:
                        selectedOption =
                                optionValues.get(
                                        Math.clamp(
                                                optionValues.indexOf(selectedOption) + 1,
                                                0,
                                                optionValues.size() - 1));
                        break;
                    case ArrowLeft:
                        if (selectedOption == Option.ENDPOINTS && endingPoints > 0)
                            endingPoints -= 5;
                        if (selectedOption == Option.HOST_PORT && hostPort > 0) hostPort--;
                        if (selectedOption == Option.JOIN_PORT && joinPort > 0) joinPort--;
                        break;
                    case ArrowRight:
                        if (selectedOption == Option.ENDPOINTS) endingPoints += 5;
                        if (selectedOption == Option.HOST_PORT && hostPort <= 65535) hostPort++;
                        if (selectedOption == Option.JOIN_PORT && joinPort <= 65535) joinPort++;
                        break;
                }
                build();
            } else if (keyStroke.getKeyType() == KeyType.Enter) {
                if (selectedOption == Option.PLAY_HOST) {
                    host();
                } else if (selectedOption == Option.PLAY_JOIN) {
                    join();
                }
            } else if (keyStroke.getKeyType() == KeyType.Character) {
                Character c = keyStroke.getCharacter();
                // Update vars and print chars
                if (selectedOption == Option.SEED && (Character.isDigit(c) || c == '-')) {
                    SEED += c;
                } else if (selectedOption == Option.HOST
                        && (Character.isDigit(c) || c == '.' || Character.isAlphabetic(c))) {
                    host += c;
                }
                build();
            } else if (keyStroke.getKeyType() == KeyType.Backspace) {
                if (selectedOption == Option.SEED) {
                    if (SEED.length() <= 1) SEED = "";
                    else SEED = SEED.substring(0, SEED.length() - 1);
                } else if (selectedOption == Option.HOST) {
                    if (host.length() <= 1) host = "";
                    else host = host.substring(0, host.length() - 1);
                }
                build();
            }
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
        return Action.NONE;
    }
}
