package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;

public class UnoLocal extends Game {
    private final long SEED;
    private final UnoEngine engine;

    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    private final int localPlayer = 0;

    public UnoLocal() {
        this(new Random().nextLong());
    }

    public UnoLocal(long SEED) {
        this.SEED = SEED;
        this.engine = new UnoEngine(SEED);
    }

    private UnoEngine.GameState state = UnoEngine.GameState.PREGAME;
    private Integer[] cardAmounts = new Integer[4];
    private List<UnoCard> ourCards = new ArrayList<>();
    private boolean[] remotePlayers = new boolean[4];
    private int selectedCard = 0;

    protected void updateLocals() {
        state = engine.getState();
        cardAmounts = engine.getCardAmounts();
        ourCards = engine.getCards(localPlayer);
        remotePlayers = engine.getRemotePlayers();
    }

    protected synchronized void drawGame() throws IOException {
        screen.clear();
        g.setForegroundColor(TextColor.ANSI.WHITE);
        int W = WIDTH.get(), H = HEIGHT.get();

        if (state == UnoEngine.GameState.PREGAME) {
            // draw second player's cards
            for (int i = 0; i < 13; i++) {
                int startingY = (H / 2) - (26) / 2 - (Card.height / 2);
                Card.drawCardBack(4, startingY + (i * 2), TextColor.ANSI.WHITE);
            }
            // draw third player's cards
            for (int i = 0; i < 13; i++) {
                int startingX = (W / 2) - (39) / 2 - (Card.width / 2);
                Card.drawCardBack(startingX + (i * 3), 2, TextColor.ANSI.WHITE);
            }
            // draw fourth player's cards
            for (int i = 0; i < 13; i++) {
                int startingY = (H / 2) - (26) / 2 - (Card.height / 2);
                Card.drawCardBack(W - 13, startingY + (i * 2), TextColor.ANSI.WHITE);
            }

            // Our cards
            {
                int startingX = (W / 2) - (39) / 2 - (Card.width / 2);
                for (int i = 0; i < 13; i++) {
                    int x = startingX + (i * 3);
                    int y = H - 7;
                    Card.drawCardBack(x, y, TextColor.ANSI.WHITE);
                }
            }

            Main.drawText(W / 2, H / 2 - 1, "Players:");
            for (int i = 0; i < 4; i++) {
                Main.drawText(
                        W / 2,
                        H / 2 + i,
                        "Player "
                                + i
                                + " - "
                                + (i == localPlayer
                                        ? "Local"
                                        : remotePlayers[i] ? "Remote" : "Bot"));
            }

            if (!isRemoteGame()) Main.drawText(W / 2, H / 2 + 5, "Press enter to start game");
        } else if (state == UnoEngine.GameState.PLAYING) {
            // draw second player's cards
            {
                int y = (H / 2) - (UnoCard.height / 2);
                int startingY = y - (cardAmounts[1] * 2) / 2;
                for (int i = 0; i < cardAmounts[1]; i++) {
                    UnoCard.drawCardBack(4, startingY + (i * 2), TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = 4 + (UnoCard.width / 2);
                int infoY = y - 16;
                Main.drawText(infoX, infoY, "Player " + ((localPlayer + 1) % 4));
            }
            // draw third player's cards
            {
                int x = (W / 2) - (UnoCard.width / 2);
                int startingX = x - (cardAmounts[2] * 3) / 2;
                for (int i = 0; i < cardAmounts[2]; i++) {
                    UnoCard.drawCardBack(startingX + (i * 3), 2, TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = x - 7 - (39 / 2);
                int infoY = 2 + (UnoCard.height / 2);
                Main.drawText(infoX, infoY, "Player " + ((localPlayer + 2) % 4));
            }
            // draw fourth player's cards
            {
                int y = (H / 2) - (UnoCard.height / 2);
                int startingY = y - (cardAmounts[3] * 2) / 2;
                for (int i = 0; i < cardAmounts[3]; i++) {
                    UnoCard.drawCardBack(W - 13, startingY + (i * 2), TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = W - (4 + (UnoCard.width / 2));
                int infoY = y - 16;
                Main.drawText(infoX, infoY, "Player " + ((localPlayer + 3) % 4));
            }

            // Our cards
            {
                List<UnoCard> cards = ourCards;
                if (selectedCard < 0 || selectedCard >= cards.size()) selectedCard = 0;
                int preX = (W / 2) - (UnoCard.width / 2);
                int startingX = preX - (cards.size() * 3) / 2;
                for (UnoCard card : cards) {
                    int index = cards.indexOf(card);
                    int x = startingX + (index * 3);
                    int y = H - 7 - (index == selectedCard ? 2 : 0);

                    card.draw(x, y, true);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
            }
        }

        screen.refresh(Screen.RefreshType.AUTOMATIC);
    }

    public boolean isRemoteGame() {
        return false;
    }

    @Override
    public Game newGame() {
        return new UnoLocal();
    }

    @Override
    public Game restart() {
        return new UnoLocal(SEED);
    }

    @Override
    public long getSeed() {
        return SEED;
    }

    @Override
    public void resize() {
        try {
            drawGame();
        } catch (IOException e) {
            System.out.println("Ignored exception: " + e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        return Action.NONE;
    }
}
