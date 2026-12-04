package me.pintoadmin.cardTerminal.games.pyramid;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.screens.*;

public class PyramidOptions extends GameOptions {
    private final long suggestedSeed = new Random().nextLong();
    private String SEED = "";

    private Option selectedOption = Option.SEED;

    private enum Option {
        SEED,
        PLAY
    }

    public PyramidOptions(String name) {
        super(name);
    }

    private void build() throws IOException {
        screen.clear();

        reset();
        g.enableModifiers(SGR.BOLD);
        mainBorder(getName());

        Column col = new Column();
        Column col2 = new Column();

        col.add(
                new Column.StringOption(
                        () -> selectedOption == Option.SEED,
                        "SEED",
                        SEED,
                        String.valueOf(suggestedSeed)));
        col.add(new Column.ButtonOption(0, () -> selectedOption == Option.PLAY, "Play"));
        col2.add(
                new Column.StringMapInfo(
                        "Keybinds",
                        new LinkedHashMap<>() {
                            {
                                put("Move cursor", "◀ ▶");
                                put("Select Card ", "Space");
                                put("Move cursor to discard", "Tab");
                                put("Draw card", "Backtick (`)");
                                put("Undo/Redo", "Brackets ([/])");
                                put("Restart with new seed", "F10");
                                put("Restart with same seed", "F12");
                            }
                        }));
        col2.add(
                new Column.StringMapInfo(
                        "Statistics",
                        new LinkedHashMap<>() {
                            {
                                put(
                                        "Average Moves",
                                        String.valueOf(
                                                StatsManager.getAverageInt("moves", "pyramid")));
                                put(
                                        "Average Deck Cycles",
                                        String.valueOf(
                                                StatsManager.getAverageInt(
                                                        "deckCycles", "pyramid")));
                            }
                        }));

        col2.startContainer("History");
        for (Map<String, Object> game : StatsManager.getGames("pyramid").reversed()) {
            String seed = game.get("seed").toString();
            String moves = game.get("moves").toString();
            String deckCycles = game.get("deckCycles").toString();
            String elapsed =
                    String.format("%.3f", Integer.parseInt(game.get("elapsed").toString()) / 1000.0)
                            + "s";

            col2.add(
                    new Column.StringMapInfo(
                            game.get("time").toString(),
                            new LinkedHashMap<>() {
                                {
                                    put("Seed", seed);
                                    put("Moves", moves);
                                    put("Deck Cycles", deckCycles);
                                    put("Elapsed", elapsed);
                                }
                            }));
        }
        col2.endContainer();

        col.draw();
        col2.draw();

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    @Override
    public void resize() {
        try {
            build();
        } catch (IOException e) {
            System.out.println("Ignored exception" + e.getMessage());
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
                }
                build();
            } else if (keyStroke.getKeyType() == KeyType.Enter) {
                if (selectedOption == Option.PLAY) {
                    Main.getInstance()
                            .setCurrentScreen(
                                    !(SEED.isEmpty() || SEED.equals("-"))
                                            ? new Pyramid(
                                                    Long.parseLong(
                                                            SEED.substring(
                                                                    0,
                                                                    Math.min(18, SEED.length()))))
                                            : new Pyramid(suggestedSeed));
                }
            } else if (keyStroke.getKeyType() == KeyType.Character) {
                Character c = keyStroke.getCharacter();
                // Update vars and print chars
                if (selectedOption == Option.SEED
                        && (Character.isDigit(c) || (SEED.isEmpty() && c == '-'))) {
                    SEED = String.valueOf(SEED) + c;
                }
                build();
            } else if (keyStroke.getKeyType() == KeyType.Backspace) {
                if (selectedOption == Option.SEED) {
                    if (SEED.length() == 1) SEED = "";
                    else SEED = SEED.substring(0, SEED.length() - 1);
                }
                build();
            }
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
        return Action.NONE;
    }
}
