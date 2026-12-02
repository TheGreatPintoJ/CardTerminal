package me.pintoadmin.cardTerminal.games.gaps;

import me.pintoadmin.cardTerminal.*;

public class GapsMove {
    private final Gaps gaps;
    private final Type type;
    private final Card card;
    private final Integer[] fromLoc;
    private final Integer[] toLoc;

    public enum Type {
        MOVE,
        REDEAL
    }

    public GapsMove(Gaps gaps, Type type, Card card, Integer[] fromLoc, Integer[] toLoc) {
        this.gaps = gaps;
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
        }
    }

    public void undo() {
        if (type == Type.MOVE) {
            gaps.stock.get(toLoc[0]).set(toLoc[1], null);
            gaps.stock.get(fromLoc[0]).set(fromLoc[1], card);
        }
    }
}
