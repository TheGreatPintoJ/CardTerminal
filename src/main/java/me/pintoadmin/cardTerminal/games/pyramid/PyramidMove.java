package me.pintoadmin.cardTerminal.games.pyramid;

import me.pintoadmin.cardTerminal.*;

public class PyramidMove {
    private final Pyramid pyramid;
    private final Card[][] stock;
    private final Deck deck;
    private final Type type;
    private final Integer[] firstCard;
    private final Integer[] secondCard;

    public enum Type {
        SINGLE,
        PAIR,
        DRAW
    }

    public PyramidMove(Pyramid pyramid, Type type, Integer[] firstCard, Integer[] secondCard) {
        this.pyramid = pyramid;
        stock = pyramid.stock;
        deck = pyramid.deck;
        this.type = type;
        this.firstCard = firstCard;
        this.secondCard = secondCard;
    }

    public void execute() {
        if (type == Type.SINGLE) {
            if (firstCard == null) {
                deck.removeTopDiscard();
            } else {
                stock[firstCard[0]][firstCard[1]] = null;
            }
        } else if (type == Type.PAIR) {
            if (firstCard == null || firstCard[0] == null || firstCard[1] == null) {
                if (deck.getTopDiscard() != null) {
                    if (deck.getTopDiscard().getRank().toInt()
                                    + stock[secondCard[0]][secondCard[1]].getRank().toInt()
                            == 13) {
                        deck.removeTopDiscard();
                        stock[secondCard[0]][secondCard[1]] = null;
                    }
                }
            } else {
                if (stock[firstCard[0]][firstCard[1]].getRank().toInt()
                                + stock[secondCard[0]][secondCard[1]].getRank().toInt()
                        == 13) {
                    stock[firstCard[0]][firstCard[1]] = null;
                    stock[secondCard[0]][secondCard[1]] = null;
                }
            }
        } else if (type == Type.DRAW) {
            deck.discardCard(deck.drawCard());
        }
    }

    public void undo() {}
}
