package me.pintoadmin.cardTerminal.games.solitaire;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.dev.solitaire.*;
import me.pintoadmin.cardTerminal.screens.GameOptions;

public class SolitaireOptions extends GameOptions {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final Supplier<Integer> W = () -> g.getSize().getColumns();
    private final Supplier<Integer> H = () -> g.getSize().getRows();

    private long suggestedSeed = new Random().nextLong();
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
        PLAY
    }

    public SolitaireOptions(String name) {
        super(name);
    }

    private void build() throws IOException {
        screen.clear();
        Arrays.stream(SGR.values()).toList().forEach(g::disableModifiers);
        g.enableModifiers(SGR.BOLD);

        int W = this.W.get(), H = this.H.get();

        Main.drawRectangle(0, 0, W - 1, H - 1);
        Main.drawText(W / 2, 0, " " + getName() + " ");

        if (selectedOption == Option.SEED) g.enableModifiers(SGR.REVERSE);
        Main.drawRectangle(8, 1, (W - 2) / 2, 3);
        g.disableModifiers(SGR.REVERSE);
        Main.drawTextLeft(2, 2, "SEED:");
        if (SEED.isEmpty()) g.setForegroundColor(new TextColor.RGB(100, 100, 100));
        Main.drawTextLeft(9, 2, String.valueOf(SEED.isEmpty() ? suggestedSeed : SEED));
        if (SEED.isEmpty()) g.setForegroundColor(TextColor.ANSI.WHITE);

        if (selectedOption == Option.TYPE) g.enableModifiers(SGR.REVERSE);
        Main.drawRectangle(8, 4, (W - 2) / 2, 6);
        g.disableModifiers(SGR.REVERSE);
        Main.drawTextLeft(2, 5, "TYPE:");
        g.setCharacter(9, 5, '<');
        Main.drawText(Math.abs((8 + W) / 4), 5, type.name());
        g.setCharacter(W / 2 - 2, 5, '>');

        if (selectedOption == Option.AUTOPLAY) g.enableModifiers(SGR.REVERSE);
        Main.drawRectangle((W / 2) - 5, 7, W / 2 - 1, 9);
        Main.drawText((W / 2) - 3, 8, autoPlay ? " X " : "   ");
        g.disableModifiers(SGR.REVERSE);
        Main.drawTextLeft(2, 8, "AutoPlay:");

        if (selectedOption == Option.PLAY) g.enableModifiers(SGR.REVERSE);
        Main.drawText(W / 2, H - 1, " Play ");
        g.disableModifiers(SGR.REVERSE);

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

            Main.drawRectangle(W / 2, startY + 1, W - 2, startY + 4);
            Main.drawText(3 * W / 4, startY + 1, " Statistics ");
            Main.drawTextLeft(W / 2 + 1, startY + 2, "Average Time");
            Main.drawTextRight(
                    W - 2,
                    startY + 2,
                    String.valueOf(StatsManager.getAverageLong("time", "solitaire") / 1000.0));
            Main.drawTextLeft(W / 2 + 1, startY + 3, "Average Moves");
            Main.drawTextRight(
                    W - 2,
                    startY + 3,
                    String.valueOf(StatsManager.getAverageInt("moves", "solitaire")));

            Main.drawRectangle(W / 2, startY + 5, W - 2, H - 2);
            Main.drawText(3 * W / 4, startY + 5, " History ");
            startY += 6;
            int i = 0;
            for (Map<String, Object> map : StatsManager.getGames("solitaire").reversed()) {
                if (startY + i + 4 >= H - 2) {
                    Main.drawText(3 * W / 4, startY + i, "● ● ●");
                    break;
                }

                String seed = map.get("seed").toString();
                int moves = Integer.parseInt(map.get("moves").toString());
                long elapsed = Long.parseLong(map.get("elapsed").toString());

                Main.drawRectangle(W / 2 + 1, startY + i, W - 3, startY + i + 4);
                Main.drawText(3 * W / 4, startY + i, map.get("time").toString());

                Main.drawTextLeft(W / 2 + 2, startY + i + 1, "Seed: " + seed);
                Main.drawTextLeft(W / 2 + 2, startY + i + 2, "Moves: " + moves);
                Main.drawTextLeft(W / 2 + 2, startY + i + 3, "Time: " + (elapsed / 1000.0));

                i += 5;
            }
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
                                ? new Solitaire(type, Long.parseLong(SEED))
                                : new Solitaire());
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
                            long seed = !SEED.isEmpty() ? Long.parseLong(digits) : suggestedSeed;
                            if (!AutoPlay.start(seed, 60, type)) build();
                        } catch (Exception e) {
                            System.out.println("AutoPlay failed: " + e);
                            build();
                        }
                    else
                        Main.getInstance()
                                .setCurrentScreen(
                                        !SEED.isEmpty()
                                                ? new Solitaire(
                                                        type, Long.parseLong(SEED.substring(0, 18)))
                                                : new Solitaire(type, suggestedSeed));
                }
            } else if (keyStroke.getKeyType() == KeyType.Character) {
                Character c = keyStroke.getCharacter();
                // Update vars and print chars
                if (selectedOption == Option.SEED && (Character.isDigit(c) || c == '-')) {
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
