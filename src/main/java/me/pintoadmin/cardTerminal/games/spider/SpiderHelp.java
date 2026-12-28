package me.pintoadmin.cardTerminal.games.spider;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import me.pintoadmin.cardTerminal.*;

public class SpiderHelp extends CustomScreen {
    public SpiderHelp() {
        resize();
    }

    private void drawHelp() throws IOException {
        screen.clear();

        int W = WIDTH.get(), H = HEIGHT.get();

        setCursor(W / 2, 2, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("How to play");
        g.disableModifiers(SGR.BOLD);

        cursorText("Stack cards to make runs (King through ace)");
        cursorText("Move cards into empty columns to order your cards");
        cursorText("Clear the tableau to win");

        refresh(Screen.RefreshType.COMPLETE);
    }

    @Override
    public void resize() {
        try {
            drawHelp();
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        if (keyStroke.getKeyType() == KeyType.Escape) {
            Main.getInstance().setCurrentScreen(new SpiderOptions("Spider"));
            resize();
            return Action.NULL;
        }
        return Action.NONE;
    }
}
