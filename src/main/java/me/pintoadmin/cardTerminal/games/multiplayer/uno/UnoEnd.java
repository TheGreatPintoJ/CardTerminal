package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;
import me.pintoadmin.cardTerminal.screens.*;

import java.io.*;
import java.util.*;
import java.util.stream.*;

import static me.pintoadmin.cardTerminal.Main.*;

public class UnoEnd extends EndScreen {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;
    private final UnoLocal unoLocal;
    private final UnoLocal.Stats stats;

    public UnoEnd(UnoLocal local) {
        this.unoLocal = local;
        super(String.valueOf(local.getSeed()), "Uno", new HashMap<>());
        stats = unoLocal.newStats();

        addStat("Seed", String.valueOf(unoLocal.getSeed()));
        addStat("Player", String.valueOf(stats.player));
        addStat("Winner", String.valueOf(stats.winner));
        addStat("Elapsed Time", String.format("%.3f", stats.elapsed / 1000.0) + "s");
        addStat("Score", String.valueOf(stats.score));

        show();
        StatsManager.addGame("uno", stats);
    }

    @Override
    public void resize() {
        show();
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        if (keyStroke.getKeyType() == KeyType.Escape) {
            return Action.BACK_TO_MENU;
        } else if (keyStroke.getKeyType() == KeyType.Character) {
            char key = keyStroke.getCharacter();
            switch (key) {
                case 'n':
                    Main.getInstance().setCurrentScreen(unoLocal.newGame());
                    break;
                case 'r':
                    Main.getInstance().setCurrentScreen(unoLocal.restart());
                    break;
            }
        }
        return Action.NONE;
    }

    @Override
    public void show() {
        try {
            int W = g.getSize().getColumns();
            int H = g.getSize().getRows();

            screen.clear();
            g.enableModifiers(SGR.BLINK);
            g.setBackgroundColor(BLACK);
            g.setForegroundColor(TextColor.ANSI.WHITE);
            if (stats.winner == stats.player) {
                // @formatter:off
                // https://patorjk.com/software/taag (coder mini)
                Main.drawText(W/2, 3, "▄▄▄   ▄▄▄   ▄▄▄▄▄   ▄▄▄  ▄▄▄   ▄▄▄▄  ▄▄▄  ▄▄▄▄ ▄▄▄▄▄ ▄▄▄    ▄▄▄");
                Main.drawText(W/2, 4, "███   ███ ▄███████▄ ███  ███   ▀███  ███  ███▀  ███  ████▄  ███");
                Main.drawText(W/2, 5, "▀███▄███▀ ███   ███ ███  ███    ███  ███  ███   ███  ███▀██▄███");
                Main.drawText(W/2, 6, "  ▀███▀   ███▄▄▄███ ███▄▄███    ███▄▄███▄▄███   ███  ███  ▀████");
                Main.drawText(W/2, 7, "   ███     ▀█████▀  ▀██████▀     ▀████▀████▀   ▄███▄ ███    ███");
                // @formatter:on
            } else {
                // @formatter:off
                Main.drawText(W/2, 3, " ▄▄▄▄▄▄▄    ▄▄▄▄   ▄▄▄      ▄▄▄  ▄▄▄▄▄▄▄     ▄▄▄▄▄   ▄▄▄▄  ▄▄▄▄  ▄▄▄▄▄▄▄ ▄▄▄▄▄▄▄  ");
                Main.drawText(W/2, 4, "███▀▀▀▀▀  ▄██▀▀██▄ ████▄  ▄████ ███▀▀▀▀▀   ▄███████▄ ▀███  ███▀ ███▀▀▀▀▀ ███▀▀███▄");
                Main.drawText(W/2, 5, "███       ███  ███ ███▀████▀███ ███▄▄      ███   ███  ███  ███  ███▄▄    ███▄▄███▀");
                Main.drawText(W/2, 6, "███  ███▀ ███▀▀███ ███  ▀▀  ███ ███        ███▄▄▄███  ███▄▄███  ███      ███▀▀██▄ ");
                Main.drawText(W/2, 7, "▀██████▀  ███  ███ ███      ███ ▀███████    ▀█████▀    ▀████▀   ▀███████ ███  ▀███");
                // @formatter:on
            }
            terminal.bell();
            g.disableModifiers(SGR.BLINK);

            int startY = 15;
            Main.drawText(
                    W / 2, startY - 2, "Uno" + (unoLocal.isRemoteGame() ? " (remote)" : ""));
            Main.drawRectangle(W / 4 - 1, startY - 1, 3 * W / 4 + 1, startY + gameStats.size());
            for (Map.Entry<String, String> stat : gameStats.entrySet()) {
                String k = stat.getKey(), v = stat.getValue();

                Main.drawTextLeft(W / 4, startY, k);
                Main.drawTextRight(3 * W / 4, startY, v);

                startY++;
            }

            Main.drawRectangle(W / 4 - 1, startY + 1, 3 * W / 4 + 1, startY + 6);

            int i = 0;
            for (Integer score : unoLocal.wonDeals) {
                Main.drawTextLeft(W / 4, startY + 2, "Player " + i);
                Main.drawTextRight(3 * W / 4, startY + 2, String.valueOf(score));

                startY++;
                i++;
            }

            Main.drawText(W / 2, H - 5, "Press N for a new game, or R to restart this seed");

            Main.refresh(Screen.RefreshType.COMPLETE);
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
    }
}
