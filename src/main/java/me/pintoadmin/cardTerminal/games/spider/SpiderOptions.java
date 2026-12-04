package me.pintoadmin.cardTerminal.games.spider;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.solitaire.*;
import me.pintoadmin.cardTerminal.screens.*;

public class SpiderOptions extends GameOptions {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final Supplier<Integer> W = () -> g.getSize().getColumns();
    private final Supplier<Integer> H = () -> g.getSize().getRows();

    private long suggestedSeed = new Random().nextLong();
    private String SEED = "";
    private Spider.GameType type = Spider.GameType.SUIT1;

    private SpiderOptions.Option selectedOption = SpiderOptions.Option.SEED;

    private final LinkedHashMap<String, String> keybinds =
            new LinkedHashMap<>() {
                {
                    put("Move cursor", "◀ ▲ ▼ ▶");
                    put("Select Card ", "Space");
                    put("Deal Row", "Backtick (`)");
                    put("Deselect", "Dash (-)");
                    put("Undo/redo", "Brackets ([/])");
                    put("Restart with new seed", "F10");
                    put("Restart with same seed", "F12");
                }
            };

    private enum Option {
        SEED,
        TYPE,
        PLAY
    }

    public SpiderOptions(String name) {
        super(name);
    }

    private void build() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);
        g.enableModifiers(SGR.BOLD);

        int W = this.W.get(), H = this.H.get();

        mainBorder(getName());

        reset();
        Column col = new Column();
        Column col2 = new Column();

        col.add(
                new Column.StringOption(
                        () -> selectedOption == Option.SEED,
                        "SEED",
                        SEED,
                        String.valueOf(suggestedSeed)));
        col.add(new Column.EnumOption(() -> selectedOption == Option.TYPE, "TYPE", type));
        col.add(new Column.ButtonOption(0, () -> selectedOption == Option.PLAY, "Play"));
        col.draw();

        col2.add(new Column.StringMapInfo("Keybinds", keybinds));
        col2.add(
                new Column.StringMapInfo(
                        "Statistics",
                        new LinkedHashMap<>() {
                            {
                                put(
                                        "Average Time",
                                        String.valueOf(
                                                StatsManager.getAverageLong("elapsed", "spider")
                                                        / 1000.0));
                                put(
                                        "Average Moves",
                                        String.valueOf(
                                                StatsManager.getAverageInt("moves", "spider")));
                            }
                        }));
        col2.startContainer("History");
        for (Map<String, Object> game : StatsManager.getGames("spider").reversed()) {
            String seed = game.get("seed").toString();
            String moves = game.get("moves").toString();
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
                                    put("Elapsed", elapsed);
                                }
                            }));
        }
        col2.endContainer();
        col2.draw();

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    public void start() {
        Main.getInstance()
                .setCurrentScreen(
                        !(SEED.isEmpty() || SEED.equals("-"))
                                ? new Spider(
                                        Long.parseLong(
                                                SEED.substring(0, Math.min(18, SEED.length()))),
                                        type)
                                : new Spider());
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
                List<Spider.GameType> typeValues = Arrays.stream(Spider.GameType.values()).toList();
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
                        if (selectedOption == Option.TYPE)
                            type =
                                    typeValues.get(
                                            Math.clamp(
                                                    typeValues.indexOf(type) - 1,
                                                    0,
                                                    typeValues.size() - 1));
                        break;
                    case ArrowRight:
                        if (selectedOption == Option.TYPE)
                            type =
                                    typeValues.get(
                                            Math.clamp(
                                                    typeValues.indexOf(type) + 1,
                                                    0,
                                                    typeValues.size() - 1));
                        break;
                }
                build();
            } else if (keyStroke.getKeyType() == KeyType.Enter) {
                /*if (selectedOption == SpiderOptions.Option.AUTOPLAY) {
                    autoPlay = !autoPlay;
                    build();
                } else */
                if (selectedOption == SpiderOptions.Option.PLAY) {
                    /*if (autoPlay)
                        AutoPlay.main(
                                new String[] {
                                        String.valueOf(SEED != 0 ? SEED : suggestedSeed),
                                        String.valueOf(60),
                                        type.name()
                                });
                    else*/
                    Main.getInstance()
                            .setCurrentScreen(
                                    !(SEED.isEmpty() || SEED.equals("-"))
                                            ? new Spider(
                                                    Long.parseLong(
                                                            SEED.substring(
                                                                    0,
                                                                    Math.min(18, SEED.length()))),
                                                    type)
                                            : new Spider(suggestedSeed, type));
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
                if (selectedOption == SpiderOptions.Option.SEED) {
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
