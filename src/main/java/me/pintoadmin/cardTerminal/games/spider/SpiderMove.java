package me.pintoadmin.cardTerminal.games.spider;

import com.googlecode.lanterna.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import me.pintoadmin.cardTerminal.*;

class SpiderMove {
    private final UUID uuid = UUID.randomUUID();
    private final Spider spider;
    private final Card card;
    private final Integer toIndex;
    private int fromIndex;
    private final SpiderMove.Type type;
    private LinkedList<Card> runCards = new LinkedList<>();
    private Card revealedCard; // face-down card this move uncovered, or null

    enum Type {
        MOVE,
        DEAL,
        RUN
    }

    SpiderMove(Spider spider, Card card, Integer toIndex, Type type) {
        this.spider = spider;
        this.card = card;
        this.toIndex = toIndex;
        this.type = type;
    }

    public boolean execute() {
        synchronized (spider) {
            return executeLocked();
        }
    }

    private boolean executeLocked() {
        AtomicBoolean res = new AtomicBoolean(true);
        switch (type) {
            case MOVE:
                fromIndex =
                        spider.getStock()
                                .indexOf(
                                        spider.getStock().stream()
                                                .filter(l -> l.contains(card))
                                                .toList()
                                                .getFirst());
                LinkedList<Card> fromPile = spider.getStock().get(fromIndex);
                LinkedList<Card> toPile = spider.getStock().get(toIndex);

                if (!toPile.isEmpty()
                        && (toPile.getLast().getRank().toInt() != card.getRank().toInt() + 1
                                || toPile.getLast().getSuit() != card.getSuit())) return false;

                LinkedList<Card> movingCards =
                        new LinkedList<>(spider.getRun(fromPile, fromPile.indexOf(card)));

                revealedCard = faceDownBelow(fromPile, card);
                movingCards.forEach(Card::clear);
                if (!fromPile.removeAll(movingCards)) res.set(false);
                if (!toPile.addAll(movingCards)) res.set(false);
                break;
            case DEAL:
                spider.animations
                        .sequence()
                        .then(() -> spider.animActive = true)
                        .frames(
                                10,
                                100,
                                col -> {
                                    synchronized (spider) {
                                        Card card = spider.getDeck().drawCard();
                                        if (card != null) {
                                            if (!spider.getStock().get(col).add(card))
                                                res.set(false);
                                            card.setTextColor(
                                                    Main.dimColor(TextColor.ANSI.CYAN, 0.7f));
                                        }
                                        spider.resize();
                                    }
                                })
                        .then(() -> spider.animActive = false)
                        .start();
                break;
            case RUN:
                revealedCard = faceDownBelow(spider.getStock().get(toIndex), runCards.getFirst());
                spider.animations
                        .sequence()
                        .then(() -> spider.animActive = true)
                        .frames(
                                runCards.size(),
                                75,
                                f -> {
                                    synchronized (spider) {
                                        boolean localRes =
                                                spider.getStock()
                                                        .get(toIndex)
                                                        .remove(runCards.reversed().get(f));
                                        if (!localRes) res.set(false);
                                        spider.resize();
                                    }
                                })
                        .then(() -> spider.animActive = false)
                        .start();
                break;
        }
        return res.get();
    }

    public void undo() {
        synchronized (spider) {
            undoLocked();
        }
    }

    private void undoLocked() {
        switch (type) {
            case MOVE:
                LinkedList<Card> fromPile = spider.getStock().get(fromIndex);
                LinkedList<Card> toPile = spider.getStock().get(toIndex);

                LinkedList<Card> movingCards =
                        new LinkedList<>(spider.getRun(toPile, toPile.indexOf(card)));

                movingCards.forEach(Card::clear);
                fromPile.addAll(movingCards);
                toPile.removeAll(movingCards);
                if (revealedCard != null) revealedCard.setFlipped(false);
                break;
            case DEAL:
                spider.animations
                        .sequence()
                        .then(() -> spider.animActive = true)
                        .frames(
                                10,
                                100,
                                c -> {
                                    synchronized (spider) {
                                        int col = 9 - c;
                                        Card card = spider.getStock().get(col).getLast();
                                        if (card != null) {
                                            spider.getStock().get(col).remove(card);
                                            card.setFlipped(false);
                                            spider.getDeck().addTopDeck(card);
                                        }
                                        spider.resize();
                                    }
                                })
                        .then(() -> spider.animActive = false)
                        .start();
                break;
            case RUN:
                spider.getStock().get(toIndex).addAll(runCards);
                if (revealedCard != null) revealedCard.setFlipped(false);
                spider.finishedRuns--;
                break;
        }
    }

    private static Card faceDownBelow(LinkedList<Card> pile, Card firstMoved) {
        int i = pile.indexOf(firstMoved);
        if (i <= 0) return null;
        Card below = pile.get(i - 1);
        return below.isFaceup() ? null : below;
    }

    public Card getCard() {
        return card;
    }

    public Integer getToIndex() {
        return toIndex;
    }

    Type getType() {
        return type;
    }

    public void setRunCards(LinkedList<Card> runCards) {
        this.runCards = runCards;
    }
}
