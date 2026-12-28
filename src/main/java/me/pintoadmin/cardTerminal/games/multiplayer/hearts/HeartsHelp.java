package me.pintoadmin.cardTerminal.games.multiplayer.hearts;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.spider.*;

public class HeartsHelp extends CustomScreen {
    public HeartsHelp() {
        resize();
    }

    private void drawHelp() throws IOException {
        screen.clear();

        int W = WIDTH.get(), H = HEIGHT.get();

        setCursor(W / 2, 2, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("How to play");
        g.disableModifiers(SGR.BOLD);

        cursorText("Pass cards to other players");
        moveCursor(0, -1);
        cursorText(
                "First round passes left, second passes right, third passes across, and the fourth round has no passing");
        moveCursor(0, -1);
        cursorText("This cycle repeats for the entire game");
        cursorText("Play cards during tricks");
        cursorText("Avoid winning tricks containing hearts or the queen of spades");

        moveCursor(0, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("Rules");
        g.disableModifiers(SGR.BOLD);

        cursorText("Tricks can only be led with hearts once hearts have been broken");
        cursorText("Highest rank of the led suit wins each trick");
        cursorText("The game ends when a player reaches the ending score (default 50)");

        moveCursor(0, 1);
        g.enableModifiers(SGR.BOLD);
        cursorText("Scoring");
        g.disableModifiers(SGR.BOLD);

        cursorText("Each heart scores one point");
        cursorText("The queen of spades scores thirteen points");
        cursorText("The player with the least points wins");
        moveCursor(0, -1);
        cursorText("Ties are broken by playing another round");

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
            Main.getInstance().setCurrentScreen(new HeartsOptions("Hearts"));
            resize();
            return Action.NULL;
        }
        return Action.NONE;
    }
}
