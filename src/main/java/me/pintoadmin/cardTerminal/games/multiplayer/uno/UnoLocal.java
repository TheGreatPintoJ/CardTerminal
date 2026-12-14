package me.pintoadmin.cardTerminal.games.multiplayer.uno;

import com.googlecode.lanterna.*;
import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.hearts.*;

public class UnoLocal extends Game {
    private final long SEED;
    private final int endingScore;
    private final UnoEngine engine;

    private final Timeline animations = new Timeline("Hearts animations");

    private final long startTime = System.nanoTime();
    private final Supplier<Long> time =
            () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

    private final Screen screen = Main.screen;
    private final TextGraphics g = Main.g;

    protected int localPlayer = 0;
    private int escapeCount = 0;
    private volatile boolean holdingEnd = false;

    private UnoEnd endScreen;

    public UnoLocal() {
        this(new Random().nextLong(), 5);
    }

    public UnoLocal(int endingScore) {
        this(new Random().nextLong(), endingScore);
    }

    public UnoLocal(long SEED, int endingScore) {
        this.SEED = SEED;
        this.endingScore = endingScore;
        this.engine = new UnoEngine(SEED, endingScore);

        engine.getServer().addLocalClient(this);
        updateLocals();

        resize();
    }

    protected UnoLocal(boolean remote) {
        SEED = 0;
        endingScore = 5;
        engine = null;
        ourCards = new ArrayList<>();
        topDiscard = null;
        wonDeals = new int[4];
        state = UnoEngine.GameState.PREGAME;
    }

    protected int selectedCard = 0;
    protected int selectedColor = 0;

    protected boolean invalidPlayError = false;
    protected boolean falseCallError = false;

    protected UnoEngine.GameState state = UnoEngine.GameState.PREGAME;
    protected Integer[] cardAmounts = new Integer[4];
    protected List<UnoCard> ourCards = new ArrayList<>();
    protected UnoCard topDiscard;
    protected boolean[] remotePlayers = new boolean[4];
    protected int startingPlayer = 0;
    protected int currentPlayerTurn = 0;
    protected boolean waitingForWild = false;
    protected int[] wonDeals = new int[4];

    protected boolean[] calling = new boolean[4];

    public void updateLocals() {
        state = engine.getState();
        cardAmounts = engine.getCardAmounts();
        ourCards = new ArrayList<>(engine.getCards(localPlayer));
        topDiscard = engine.getTopDiscard();
        remotePlayers = engine.getRemotePlayers();
        startingPlayer = engine.getStartingPlayer();
        currentPlayerTurn = engine.getCurrentPlayerTurn();
        waitingForWild = engine.isWaitingForWild();
        wonDeals = engine.getWonDeals();

        calling = engine.getCalling();
        handleUpdate();
    }

    protected void handleUpdate() {
        holdingEnd = false;
    }

    protected synchronized void drawGame() throws IOException {
        if (holdingEnd) {
            showEnd();
            return;
        }
        screen.clear();
        g.setForegroundColor(TextColor.ANSI.WHITE);
        int W = WIDTH.get(), H = HEIGHT.get();

        Integer[] amounts = new Integer[] {7, 7, 7, 7};
        if (state != UnoEngine.GameState.PREGAME) amounts = cardAmounts;

        if (state == UnoEngine.GameState.PREGAME || state == UnoEngine.GameState.NEW_DEAL) {
            // draw second player's cards
            for (int i = 0; i < amounts[1]; i++) {
                int startingY = (H / 2) - (amounts[1] * 2) / 2 - (Card.height / 2);
                Card.drawCardBack(4, startingY + (i * 2), TextColor.ANSI.WHITE);
            }
            // draw third player's cards
            for (int i = 0; i < amounts[2]; i++) {
                int startingX = (W / 2) - (amounts[2] * 3) / 2 - (Card.width / 2);
                Card.drawCardBack(startingX + (i * 3), 2, TextColor.ANSI.WHITE);
            }
            // draw fourth player's cards
            for (int i = 0; i < amounts[3]; i++) {
                int startingY = (H / 2) - (amounts[3] * 2) / 2 - (Card.height / 2);
                Card.drawCardBack(W - 13, startingY + (i * 2), TextColor.ANSI.WHITE);
            }

            // Our cards
            {
                int startingX = (W / 2) - (ourCards.size()) / 2 - (Card.width / 2);
                for (int i = 0; i < ourCards.size(); i++) {
                    int x = startingX + (i * 3);
                    int y = H - 7;
                    Card.drawCardBack(x, y, TextColor.ANSI.WHITE);
                }
            }

            if (state == UnoEngine.GameState.PREGAME) {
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
            } else {
                Card.drawCardBack(W / 2 - UnoCard.width, H / 2, TextColor.ANSI.WHITE);
                Card.drawCardSpace(W / 2 + 1, H / 2);
            }
        } else if (state == UnoEngine.GameState.PLAYING) {
            if (!waitingForWild) {
                Card.drawCardBack(W / 2 - UnoCard.width, H / 2, TextColor.ANSI.WHITE);
                topDiscard.draw(W / 2 + 1, H / 2, true);
            } else if (currentPlayerTurn == localPlayer) {
                // draw colors
                {
                    g.disableModifiers(SGR.BOLD);
                    for (int c = 0; c < 4; c++) {
                        for (int i = 0; i < 2 * Card.width; i++) {
                            for (int j = 0; j < Card.width - (i / 2) - 1; j++) {
                                int x = W / 2 + (c % 2 == 0 ? -i : i) - (c % 2 == 0 ? 1 : 0);
                                int y = H / 2 + (c > 1 ? j : -j) - (c > 1 ? 0 : 1);

                                if (c == selectedColor) g.enableModifiers(SGR.BLINK);
                                g.setForegroundColor(
                                        Arrays.stream(UnoCard.Color.values())
                                                .map(UnoCard.Color::toTextColor)
                                                .toList()
                                                .get(c));
                                if (i + j == Card.width * 2)
                                    g.setForegroundColor(TextColor.ANSI.WHITE);
                                g.setCharacter(x, y, '█');
                                g.setForegroundColor(TextColor.ANSI.WHITE);
                                g.disableModifiers(SGR.BLINK);
                            }
                        }
                    }
                    g.enableModifiers(SGR.BOLD);
                }
                Main.drawText(W / 2, H - 10, "Choose a color");
            } else {
                Main.drawText(W / 2, H / 2, "Player " + currentPlayerTurn + " is choosing a color");
            }

            // draw second player's cards
            {
                int thisPlayer = (localPlayer + 1) % 4;
                int y = (H / 2) - (UnoCard.height / 2);
                int startingY = y - (cardAmounts[thisPlayer] * 2) / 2;
                for (int i = 0; i < cardAmounts[thisPlayer]; i++) {
                    UnoCard.drawCardBack(4, startingY + (i * 2), TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = 4 + (UnoCard.width / 2);
                int infoY = y - 16;
                Main.drawText(infoX, infoY, "Player " + ((thisPlayer) % 4));
                if (calling[thisPlayer]) Main.drawText(infoX, infoY + 1, "UNO!");
            }
            // draw third player's cards
            {
                int thisPlayer = (localPlayer + 2) % 4;
                int x = (W / 2) - (UnoCard.width / 2);
                int startingX = x - (cardAmounts[thisPlayer] * 3) / 2;
                for (int i = 0; i < cardAmounts[thisPlayer]; i++) {
                    UnoCard.drawCardBack(startingX + (i * 3), 2, TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = x - 7 - (39 / 2);
                int infoY = 2 + (UnoCard.height / 2);
                Main.drawText(infoX, infoY, "Player " + thisPlayer);
                if (calling[thisPlayer]) Main.drawText(infoX, infoY + 1, "UNO!");
            }
            // draw fourth player's cards
            {
                int thisPlayer = (localPlayer + 3) % 4;
                int y = (H / 2) - (UnoCard.height / 2);
                int startingY = y - (cardAmounts[thisPlayer] * 2) / 2;
                for (int i = 0; i < cardAmounts[thisPlayer]; i++) {
                    UnoCard.drawCardBack(W - 13, startingY + (i * 2), TextColor.ANSI.WHITE);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
                int infoX = W - (4 + (UnoCard.width / 2));
                int infoY = y - 16;
                Main.drawText(infoX, infoY, "Player " + thisPlayer);
                if (calling[thisPlayer]) Main.drawText(infoX, infoY + 1, "UNO!");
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
                    int y =
                            H
                                    - 7
                                    - (index == selectedCard && currentPlayerTurn == localPlayer
                                            ? 2
                                            : 0);

                    card.draw(x, y, true);
                }
                g.setForegroundColor(TextColor.ANSI.WHITE);
            }

            String turnString =
                    currentPlayerTurn != localPlayer
                            ? "It is Player " + currentPlayerTurn + "'s turn"
                            : "It is your turn";
            Main.drawText(W / 2, H - 11, turnString);

            if (invalidPlayError) {
                g.setForegroundColor(TextColor.ANSI.RED);
                Main.drawText(W / 2, H - 10, "You cannot play this card");
                g.setForegroundColor(TextColor.ANSI.WHITE);
            }
            if (falseCallError) {
                g.setForegroundColor(TextColor.ANSI.RED);
                Main.drawText(W / 2, H - 10, "Failed call! +2 cards...");
                g.setForegroundColor(TextColor.ANSI.WHITE);
            }
            if (calling[localPlayer]) Main.drawText(W / 2, H - 9, "UNO!");
        } else if (state == UnoEngine.GameState.ENDED) {
            if (endScreen == null) {
                endScreen = new UnoEnd(this);
                Main.getInstance().setCurrentScreen(endScreen);
                holdingEnd = false;
            } else endScreen.show();
        }

        if (escapeCount > 0) {
            g.setForegroundColor(TextColor.ANSI.RED);
            int timesLeft = 2 - escapeCount + 1;
            Main.drawTextLeft(
                    0,
                    H - 1,
                    "Press escape "
                            + timesLeft
                            + " more time"
                            + (timesLeft == 1 ? "" : "s")
                            + " to leave");
            g.setForegroundColor(TextColor.ANSI.WHITE);
        }

        Main.refresh(Screen.RefreshType.AUTOMATIC);
    }

    private void showEnd() throws IOException {
        screen.clear();
        int W = WIDTH.get(), H = HEIGHT.get();

        Main.drawText(W / 2, H / 2 - 1, "End of round scores");
        for (int i = 0; i < 4; i++) {
            Main.drawTextLeft(W / 2 - 15, H / 2 + i, "Player " + i);
            Main.drawTextRight(W / 2 + 5, H / 2 + i, String.valueOf(wonDeals[i]));
        }

        Main.refresh(Screen.RefreshType.COMPLETE);
    }

    public void endGame() {
        holdingEnd = false;
        resize();
    }

    public void endRound() {
        holdingEnd = true;
        resize();
    }

    protected void submitPlayCard(UnoCard card) {
        if (!engine.playCard(localPlayer, card)) {
            animations
                    .sequence()
                    .frames(
                            5,
                            250,
                            f -> {
                                invalidPlayError = f % 2 == 0;
                                resize();
                            })
                    .then(
                            () -> {
                                invalidPlayError = false;
                                resize();
                            })
                    .start();
        }
    }

    protected void submitDrawCard() {
        engine.drawCard(localPlayer);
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
        return new UnoLocal(SEED, endingScore);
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
        if (keyStroke.getKeyType() != KeyType.Escape) escapeCount = 0;
        boolean cursorValid = selectedCard >= 0 && selectedCard < ourCards.size();
        switch (keyStroke.getKeyType()) {
            case Escape:
                if (escapeCount < 2) {
                    escapeCount++;
                    resize();
                    return Action.NULL;
                } else {
                    animations.close();
                    if (!isRemoteGame()) engine.endGame();
                    return Action.BACK_TO_MENU;
                }
            case ArrowLeft:
                if (waitingForWild) {
                    if (selectedColor > 0) selectedColor--;
                } else if (selectedCard > 0) selectedCard--;
                break;
            case ArrowRight:
                if (waitingForWild) {
                    if (selectedColor < 3) selectedColor++;
                } else if (selectedCard < ourCards.size() - 1) selectedCard++;
                break;
            case Character:
                // Ignore cards while paused or if the cursor is stale (e.g. empty hand during the
                // score pause). An exception here would kill the key-handler thread.
                if (keyStroke.getCharacter() == ' ' && cursorValid && !holdingEnd) {
                    if (state == UnoEngine.GameState.PLAYING) {
                        int turn = currentPlayerTurn;
                        if (turn == localPlayer) {
                            if (waitingForWild) {
                                engine.selectColor(
                                        localPlayer, UnoCard.Color.values()[selectedColor]);
                                selectedColor = 0;
                            } else {
                                UnoCard selected = ourCards.get(selectedCard);
                                submitPlayCard(selected);
                            }
                        }
                    }
                    if (state != UnoEngine.GameState.PREGAME) {
                        if (selectedCard >= ourCards.size() - 1 && selectedCard >= 0)
                            selectedCard = ourCards.size() - 1;
                    }
                } else if (keyStroke.getCharacter() == '`' && currentPlayerTurn == localPlayer) {
                    submitDrawCard();
                } else if (keyStroke.getCharacter() == 'b') {
                    if (!engine.call(localPlayer)) {
                        animations
                                .sequence()
                                .frames(
                                        3,
                                        1000,
                                        f -> {
                                            falseCallError = f % 2 == 0;
                                            resize();
                                        })
                                .then(
                                        () -> {
                                            falseCallError = false;
                                            resize();
                                        })
                                .start();
                    }
                }
                break;
            case Tab:
                //                showingScores = !showingScores;
                resize();
                return Action.NONE;
            case Enter:
                if (state == UnoEngine.GameState.PREGAME) {
                    if (!isRemoteGame()) engine.start();
                }
                break;
        }
        resize();
        return Action.NONE;
    }

    public Stats newStats() {
        return new Stats();
    }

    @SuppressWarnings("unused")
    public class Stats {
        public final String seed = String.valueOf(UnoLocal.this.SEED);
        public final int player = UnoLocal.this.localPlayer;
        public final int winner =
                IntStream.range(0, wonDeals.length)
                        .boxed()
                        .max(Comparator.comparingInt(i -> wonDeals[i]))
                        .orElse(-1);
        public final long elapsed = UnoLocal.this.time.get();
        public final String time =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-yyyy, hh:mm:ss a"));
        public final int score = wonDeals[localPlayer];
        public final boolean remote = localPlayer != 0;
    }
}
