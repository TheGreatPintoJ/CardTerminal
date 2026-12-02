package me.pintoadmin.cardTerminal.games.gaps;

import java.util.*;
import me.pintoadmin.cardTerminal.*;

public class GapsMove {
    private final Gaps gaps;
    private final Deck deck;
    private final Type type;
    private final Card card;
    private final Integer[] fromLoc;
    private final Integer[] toLoc;
    private LinkedList<LinkedList<Card>> preStock;
    private LinkedList<LinkedList<Card>> postStock;

    public enum Type {
        MOVE,
        REDEAL
    }

    public GapsMove(Gaps gaps, Type type, Card card, Integer[] fromLoc, Integer[] toLoc) {
        this.gaps = gaps;
        this.deck = gaps.deck;
        this.type = type;
        this.card = card;
        this.fromLoc = fromLoc;
        this.toLoc = toLoc;
    }

    public void execute() {
        if (type == Type.MOVE) {
            if (card.getRank() == Card.Rank.ACE) return;
            Card beforeCard = gaps.stock.get(toLoc[0]).get(toLoc[1] - 1);
            if (beforeCard != null
                    && beforeCard.getRank().toInt() == card.getRank().toInt() - 1
                    && beforeCard.getSuit() == card.getSuit()) {
                gaps.stock.get(fromLoc[0]).set(fromLoc[1], null);
                gaps.stock.get(toLoc[0]).set(toLoc[1], card);
            }
        } else if (type == Type.REDEAL) {
            preStock = new LinkedList<>(gaps.stock);
            for (LinkedList<Card> row : gaps.stock) {
                int ci = 0;
                for (Card card : row) {
                    //noinspection ConstantValue
                    Card beforeCard = ci > 0 ? row.get(ci - 1) : null;
                    //noinspection ConstantValue
                    if (card == null
                            || (beforeCard != null
                                    && card.getRank().toInt() != beforeCard.getRank().toInt() + 1
                                    && card.getSuit() == beforeCard.getSuit())) {
                        for (int i = ci; i < row.size(); i++) {
                            deck.discardCard(row.get(i));
                            row.set(i, null);
                        }
                        break;
                    }
                    ci++;
                }
            }
            deck.shuffleDiscard();
            for (LinkedList<Card> row : gaps.stock) {
                int startI = row.indexOf(null) + 1;
                for (int i = startI; i < 14; i++) {
                    row.set(i, deck.getTopDiscard());
                    deck.removeTopDiscard();
                }
            }
            postStock = new LinkedList<>(gaps.stock);
        }
    }

    public void undo() {
        if (type == Type.MOVE) {
            gaps.stock.get(toLoc[0]).set(toLoc[1], null);
            gaps.stock.get(fromLoc[0]).set(fromLoc[1], card);
        } else if (type == Type.REDEAL) {
            gaps.stock.clear();
            gaps.stock.addAll(preStock);
        }
    }

    public void setPostStock(LinkedList<LinkedList<Card>> postStock) {
        this.postStock = postStock;
    }

    public void setPreStock(LinkedList<LinkedList<Card>> preStock) {
        this.preStock = preStock;
    }
}
