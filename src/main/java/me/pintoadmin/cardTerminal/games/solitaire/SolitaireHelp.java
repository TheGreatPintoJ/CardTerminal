package me.pintoadmin.cardTerminal.games.solitaire;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import me.pintoadmin.cardTerminal.*;

public class SolitaireHelp extends CustomScreen {
    public SolitaireHelp() {
        resize();
    }

    private void drawHelp() throws IOException {
        screen.clear();

        int W = WIDTH.get(), H = HEIGHT.get();

        setCursor(W / 2, 2, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("How to play");
        g.disableModifiers(SGR.BOLD);

        cursorText("Rearrange cards");
        cursorText("Move cards into the foundation");
        cursorText("Fill the foundation to win");

        moveCursor(0, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("Rules");
        g.disableModifiers(SGR.BOLD);

        cursorText(
                "Any card can only be placed on a card with both the next highest rank and opposite color.");
        moveCursor(0, -1);
        cursorText("For example, red jacks can only be stacked onto black queens.");
        cursorText("Only kings can be moved to empty columns");
        cursorText("Cards must be added to the foundation in order, from ace to king");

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
            Main.getInstance().setCurrentScreen(new SolitaireOptions("Solitaire"));
            resize();
            return Action.NULL;
        }
        return Action.NONE;
    }
}
