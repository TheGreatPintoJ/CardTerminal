package me.pintoadmin.cardTerminal.games.solitaire;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.solitaire.dev.*;
import me.pintoadmin.cardTerminal.games.spider.*;
import me.pintoadmin.cardTerminal.screens.GameOptions;

public class SolitaireOptions extends GameOptions {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final Supplier<Integer> W = () -> g.getSize().getColumns();
    private final Supplier<Integer> H = () -> g.getSize().getRows();

    private final long suggestedSeed = new Random().nextLong();
    private String SEED = "";
    private Solitaire.GameType type = Solitaire.GameType.KLONDIKE1;
    private boolean autoPlay = false;

    private Option selectedOption = Option.SEED;

    private final LinkedHashMap<String, String> keybinds =
            new LinkedHashMap<>() {
                {
                    put("Move cursor", "◀ ▲ ▼ ▶");
                    put("Select card", "Space");
                    put("Draw card", "Backtick (`)");
                    put("Select discarded card", "Tab");
                    put("Select foundation", "qwer");
                    put("Deselect", "Dash (-)");
                    put("Undo/redo", "Brackets ([/])");
                    put("Restart with new seed", "F10");
                    put("Restart with same seed", "F12");
                }
            };

    private enum Option {
        SEED,
        TYPE,
        AUTOPLAY,
        PLAY,
        RULES
    }

    public SolitaireOptions(String name) {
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

        col.add(
                new Column.StringOption(
                        () -> selectedOption == Option.SEED,
                        "SEED",
                        SEED,
                        String.valueOf(suggestedSeed)));
        col.add(new Column.EnumOption(() -> selectedOption == Option.TYPE, "TYPE", type));
        col.add(
                new Column.BoolOption(
                        () -> selectedOption == Option.AUTOPLAY, "AutoPlay", autoPlay));
        col.add(new Column.ButtonOption(0, () -> selectedOption == Option.PLAY, "Play"));
        col.add(
                new Column.ButtonOption(
                        H - col.getTotalSize() - 1,
                        () -> selectedOption == Option.RULES,
                        "How to play"));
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
                                                StatsManager.getAverageLong("elapsed", "solitaire")
                                                        / 1000.0));
                                put(
                                        "Average Moves",
                                        String.valueOf(
                                                StatsManager.getAverageInt("moves", "solitaire")));
                            }
                        }));

        col2.startContainer("History");
        for (Map<String, Object> game : StatsManager.getGames("solitaire").reversed()) {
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

        refresh(Screen.RefreshType.AUTOMATIC);
    }

    @Override
    public void resize() {
        try {
            build();
        } catch (IOException e) {
            System.err.println("Could not draw solitaire options screen: " + e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        try {
            if (keyStroke.getKeyType() == KeyType.Escape) {
                return Action.BACK_TO_MENU;
            } else if (keyStroke.getKeyType().name().contains("Arrow")) {
                List<Option> optionValues = Arrays.stream(Option.values()).toList();
                List<Solitaire.GameType> typeValues =
                        Arrays.stream(Solitaire.GameType.values()).toList();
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
                if (selectedOption == Option.AUTOPLAY) {
                    autoPlay = !autoPlay;
                    build();
                } else if (selectedOption == Option.PLAY) {
                    if (autoPlay)
                        try {
                            String digits = SEED.substring(0, Math.min(18, SEED.length()));
                            long seed =
                                    !(SEED.isEmpty() || SEED.equals("-"))
                                            ? Long.parseLong(digits)
                                            : suggestedSeed;
                            if (!AutoPlay.start(seed, 60, type)) build();
                        } catch (Exception e) {
                            System.out.println("AutoPlay failed: " + e);
                            build();
                        }
                    else
                        Main.getInstance()
                                .setCurrentScreen(
                                        !(SEED.isEmpty() || SEED.equals("-"))
                                                ? new Solitaire(
                                                        type,
                                                        Long.parseLong(
                                                                SEED.substring(
                                                                        0,
                                                                        Math.min(
                                                                                18,
                                                                                SEED.length()))))
                                                : new Solitaire(type, suggestedSeed));
                } else if (selectedOption == Option.RULES) {
                    Main.getInstance().setCurrentScreen(new SolitaireHelp());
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
