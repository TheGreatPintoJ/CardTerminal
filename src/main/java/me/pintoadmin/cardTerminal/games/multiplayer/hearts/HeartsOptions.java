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
import me.pintoadmin.cardTerminal.games.solitaire.*;
import me.pintoadmin.cardTerminal.screens.*;

public class HeartsOptions extends GameOptions {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final long suggestedSeed = new Random().nextLong();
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
        PLAY_JOIN,
        RULES
    }

    public HeartsOptions(String name) {
        super(name);
    }

    private void build() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);
        g.enableModifiers(SGR.BOLD);

        int W = this.W.get(), H = this.H.get();

        drawRectangle(0, 0, W - 1, H - 1);
        drawText(W / 2, 0, " " + getName() + " ");

        reset();
        Column col = new Column();
        Column col2 = new Column();

        col.startContainer("");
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
        col.endContainer();
        col.add(new Column.ButtonOption(-1, () -> selectedOption == Option.PLAY_HOST, "Host"));

        col.startContainer("");
        col.add(new Column.StringOption(() -> selectedOption == Option.HOST, "HOST", host, ""));
        col.add(
                new Column.IntegerOption(
                        () -> selectedOption == Option.JOIN_PORT, "PORT", joinPort));
        col.endContainer();
        col.add(new Column.ButtonOption(-1, () -> selectedOption == Option.PLAY_JOIN, "Join"));

        col.add(
                new Column.ButtonOption(
                        H - col.getTotalSize() - 1,
                        () -> selectedOption == Option.RULES,
                        "How to play"));
        col.draw();

        col2.add(new Column.StringMapInfo("Keybinds", keybinds));

        List<Map<String, Object>> games = StatsManager.getGames("hearts");
        List<Map<String, Object>> filtered =
                games.stream().filter(m -> m.get("winner").equals(m.get("player"))).toList();
        double winPercent =
                ((int) (((double) filtered.size() / (double) games.size()) * 1000) / 10d);

        col2.add(
                new Column.StringMapInfo(
                        "Statistics",
                        new LinkedHashMap<>() {
                            {
                                put(
                                        "Average Time",
                                        String.valueOf(
                                                StatsManager.getAverageLong("elapsed", "hearts")
                                                        / 1000.0));
                                put(
                                        "Average Score",
                                        String.valueOf(
                                                StatsManager.getAverageInt("score", "hearts")));
                                put("Win Percentage", winPercent + "%");
                            }
                        }));

        col2.startContainer("History");
        for (Map<String, Object> game : games.reversed()) {
            String seed = game.get("seed").toString();
            String score = game.get("score").toString();
            String elapsed =
                    String.format("%.3f", Integer.parseInt(game.get("elapsed").toString()) / 1000.0)
                            + "s";
            String deals = game.get("deals").toString();
            String remote = game.get("remote").toString();

            col2.add(
                    new Column.StringMapInfo(
                            game.get("time").toString(),
                            new LinkedHashMap<>() {
                                {
                                    put("Seed", seed);
                                    put("Score", score);
                                    put("Time", elapsed);
                                    put("Deals", deals);
                                    put("Remote", remote);
                                }
                            }));
        }
        col2.endContainer();
        col2.draw();

        refresh(Screen.RefreshType.AUTOMATIC);
    }

    private void host() {
        Main.getInstance()
                .setCurrentScreen(
                        !(SEED.isEmpty() || SEED.equals("-"))
                                ? new HeartsLocal(
                                        Long.parseLong(
                                                SEED.substring(0, Math.min(18, SEED.length()))),
                                        endingPoints)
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
            System.err.println("Could not draw options screen: " + e.getMessage());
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
                } else if (selectedOption == Option.RULES) {
                    Main.getInstance().setCurrentScreen(new HeartsHelp());
                }
            } else if (keyStroke.getKeyType() == KeyType.Character) {
                Character c = keyStroke.getCharacter();
                // Update vars and print chars
                if (selectedOption == Option.SEED
                        && (Character.isDigit(c) || (SEED.isEmpty() && c == '-'))) {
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
