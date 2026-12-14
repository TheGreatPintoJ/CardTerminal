package me.pintoadmin.cardTerminal.screens;

import static me.pintoadmin.cardTerminal.Main.BLACK;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import com.googlecode.lanterna.terminal.*;
import java.io.*;
import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;

public class Startup extends CustomScreen {
    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final Supplier<Integer> W = () -> g.getSize().getColumns();
    private final Supplier<Integer> H = () -> g.getSize().getRows();

    // @formatter:off
    private final List<BiConsumer<Integer, Integer>> startupScreens = new ArrayList<>(){
        {
            // Big Money-ne
            add((x, y) -> {
                Main.drawText(x, y-4, "  /$$$$$$                            /$$ /$$$$$$$$                                /$$                     /$$");
                Main.drawText(x, y-3, " /$$__  $$                          | $$|__  $$__/                               |__/                    | $$");
                Main.drawText(x, y-2, "| $$  \\__/  /$$$$$$   /$$$$$$   /$$$$$$$   | $$  /$$$$$$   /$$$$$$  /$$$$$$/$$$$  /$$ /$$$$$$$   /$$$$$$ | $$");
                Main.drawText(x, y-1, "| $$       |____  $$ /$$__  $$ /$$__  $$   | $$ /$$__  $$ /$$__  $$| $$_  $$_  $$| $$| $$__  $$ |____  $$| $$");
                Main.drawText(x, y,   "| $$        /$$$$$$$| $$  \\__/| $$  | $$   | $$| $$$$$$$$| $$  \\__/| $$ \\ $$ \\ $$| $$| $$  \\ $$  /$$$$$$$| $$");
                Main.drawText(x, y+1, "| $$    $$ /$$__  $$| $$      | $$  | $$   | $$| $$_____/| $$      | $$ | $$ | $$| $$| $$  | $$ /$$__  $$| $$");
                Main.drawText(x, y+2, "|  $$$$$$/|  $$$$$$$| $$      |  $$$$$$$   | $$|  $$$$$$$| $$      | $$ | $$ | $$| $$| $$  | $$|  $$$$$$$| $$");
                Main.drawText(x, y+3, " \\______/  \\_______/|__/       \\_______/   |__/ \\_______/|__/      |__/ |__/ |__/|__/|__/  |__/ \\_______/|__/");
            });

            // Cards
            add((x, y) -> {
                Main.drawText(x,y-4, ".------..------..------..------..------..------..------..------..------..------..------..------.");
                Main.drawText(x,y-3, "|C.--. ||A.--. ||R.--. ||D.--. ||T.--. ||E.--. ||R.--. ||M.--. ||I.--. ||N.--. ||A.--. ||L.--. |");
                Main.drawText(x,y-2, "| :/\\: || (\\/) || :(): || :/\\: || :/\\: || (\\/) || :(): || (\\/) || (\\/) || :(): || (\\/) || :/\\: |");
                Main.drawText(x,y-1, "| :\\/: || :\\/: || ()() || (__) || (__) || :\\/: || ()() || :\\/: || :\\/: || ()() || :\\/: || (__) |");
                Main.drawText(x,     y, "| '--'C|| '--'A|| '--'R|| '--'D|| '--'T|| '--'E|| '--'R|| '--'M|| '--'I|| '--'N|| '--'A|| '--'L|");
                Main.drawText(x,y+1, "`------'`------'`------'`------'`------'`------'`------'`------'`------'`------'`------'`------'");
            });

            // Delta Corps Priest 1
            add((x, y) -> {
                Main.drawText(x, y-4,  " ▄████████    ▄████████    ▄████████ ████████▄      ███        ▄████████    ▄████████   ▄▄▄▄███▄▄▄▄    ▄█  ███▄▄▄▄      ▄████████  ▄█      ");
                Main.drawText(x, y-3,  "███    ███   ███    ███   ███    ███ ███   ▀███ ▀█████████▄   ███    ███   ███    ███ ▄██▀▀▀███▀▀▀██▄ ███  ███▀▀▀██▄   ███    ███ ███      ");
                Main.drawText(x, y-2,  "███    █▀    ███    ███   ███    ███ ███    ███    ▀███▀▀██   ███    █▀    ███    ███ ███   ███   ███ ███▌ ███   ███   ███    ███ ███      ");
                Main.drawText(x, y-1,  "███          ███    ███  ▄███▄▄▄▄██▀ ███    ███     ███   ▀  ▄███▄▄▄      ▄███▄▄▄▄██▀ ███   ███   ███ ███▌ ███   ███   ███    ███ ███      ");
                Main.drawText(x,    y,    "███        ▀███████████ ▀▀███▀▀▀▀▀   ███    ███     ███     ▀▀███▀▀▀     ▀▀███▀▀▀▀▀   ███   ███   ███ ███▌ ███   ███ ▀███████████ ███      ");
                Main.drawText(x, y+1,  "███    █▄    ███    ███ ▀███████████ ███    ███     ███       ███    █▄  ▀███████████ ███   ███   ███ ███  ███   ███   ███    ███ ███      ");
                Main.drawText(x, y+2,  "███    ███   ███    ███   ███    ███ ███   ▄███     ███       ███    ███   ███    ███ ███   ███   ███ ███  ███   ███   ███    ███ ███▌    ▄");
                Main.drawText(x, y+3,  "████████▀    ███    █▀    ███    ███ ████████▀     ▄████▀     ██████████   ███    ███  ▀█   ███   █▀  █▀    ▀█   █▀    ███    █▀  █████▄▄██");
                Main.drawText(x, y+4,  "                          ███    ███                                       ███    ███                                             ▀        ");
            });
        }
    };
    // @formatter:on

    public Startup() {
        resize();
    }

    private void build() throws IOException {
        screen.clear();
        g.setBackgroundColor(BLACK);
        g.setForegroundColor(TextColor.ANSI.WHITE);

        startupScreens
                .get(new Random().nextInt(startupScreens.size()))
                .accept(W.get() / 2, H.get() / 2);

        Main.refresh(Screen.RefreshType.COMPLETE);
    }

    @Override
    public void resize() {
        try {
            build();
        } catch (IOException e) {
            System.err.println("Could not draw startup screen: " + e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        return Action.NONE;
    }
}
