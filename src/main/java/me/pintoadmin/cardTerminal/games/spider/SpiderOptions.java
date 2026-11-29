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
                    put("Delselect", "Dash (-)");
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

        Main.drawRectangle(0, 0, W - 1, H - 1);
        Main.drawText(W / 2, 0, " " + getName() + " ");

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

        {
            //            int startY = 2;
            //            for (Map.Entry<String, String> entry : keybinds.entrySet()) { // keeping
            // in until history adapted for gameoptions methods
            //                startY++;
            //            }
            col2.add(new Column.StringMapInfo("Keybinds", keybinds));

            HashMap<String, String> statsMap =
                    new HashMap<>() {
                        {
                            put(
                                    "Average Time",
                                    String.valueOf(
                                            StatsManager.getAverageLong("time", "spider")
                                                    / 1000.0));
                            put(
                                    "Average Moves",
                                    String.valueOf(StatsManager.getAverageInt("moves", "spider")));
                        }
                    };
            col2.add(new Column.StringMapInfo("Statistics", statsMap));

            col2.startContainer();
            for (Map<String, Object> game : StatsManager.getGames("spider").reversed()) {
                String seed = game.get("seed").toString();
                String moves = game.get("moves").toString();
                String elapsed = game.get("elapsed").toString();

                col2.add(
                        new Column.StringMapInfo(
                                game.get("time").toString(),
                                new HashMap<>() {
                                    {
                                        put("Seed", seed);
                                        put("Moves", moves);
                                        put("Elapsed", elapsed);
                                    }
                                }));
            }
            col2.endContainer("History");

            //            Main.drawRectangle(W / 2, startY + 5, W - 2, H - 2);
            //            Main.drawText(3 * W / 4, startY + 5, " History ");
            //            startY += 6;
            //            int i = 0;
            //            for (Map<String, Object> map : StatsManager.getGames("spider").reversed())
            // {
            //                if (startY + i + 4 >= H - 2) {
            //                    Main.drawText(3 * W / 4, startY + i, "● ● ●");
            //                    break;
            //                }
            //
            //                String seed = map.get("seed").toString();
            //                int moves = Integer.parseInt(map.get("moves").toString());
            //                long elapsed = Long.parseLong(map.get("elapsed").toString());
            //
            //                Main.drawRectangle(W / 2 + 1, startY + i, W - 3, startY + i + 4);
            //                Main.drawText(3 * W / 4, startY + i, map.get("time").toString());
            //
            //                Main.drawTextLeft(W / 2 + 2, startY + i + 1, "Seed: " + seed);
            //                Main.drawTextLeft(W / 2 + 2, startY + i + 2, "Moves: " + moves);
            //                Main.drawTextLeft(W / 2 + 2, startY + i + 3, "Time: " + (elapsed /
            // 1000.0));
            //
            //                i += 5;
            //            }

            col2.draw();
        }

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    @Override
    public void setSeed(long seed) {
        SEED = String.valueOf(seed);
    }

    @Override
    public void start() {
        Main.getInstance()
                .setCurrentScreen(
                        !SEED.isEmpty()
                                ? new Spider(Long.parseLong(SEED.substring(0, 18)), type)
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
                                    !SEED.isBlank()
                                            ? new Spider(
                                                    Long.parseLong(SEED.substring(0, 18)), type)
                                            : new Spider(suggestedSeed, type));
                }
            } else if (keyStroke.getKeyType() == KeyType.Character) {
                Character c = keyStroke.getCharacter();
                // Update vars and print chars
                if (selectedOption == SpiderOptions.Option.SEED && Character.isDigit(c)) {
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
