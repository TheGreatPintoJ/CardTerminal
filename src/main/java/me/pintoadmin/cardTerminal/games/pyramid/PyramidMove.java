package me.pintoadmin.cardTerminal.games.pyramid;

import java.util.function.*;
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
        Card first = pyramid.getCard(firstCard);
        Card second = pyramid.getCard(secondCard);

        if (type == Type.SINGLE) {
            if (first == null) {
                deck.removeTopDiscard();
            } else {
                stock[firstCard[0]][firstCard[1]] = null;
            }
        } else if (type == Type.PAIR) {
            if (first == null) {
                if (deck.getTopDiscard() != null) {
                    if (deck.getTopDiscard().getRank().toInt() + second.getRank().toInt() == 13) {
                        deck.removeTopDiscard();
                        stock[secondCard[0]][secondCard[1]] = null;
                    }
                }
            } else {
                if (first.getRank().toInt() + second.getRank().toInt() == 13) {
                    stock[firstCard[0]][firstCard[1]] = null;
                    stock[secondCard[0]][secondCard[1]] = null;
                }
            }
        } else if (type == Type.DRAW) {
            if (!deck.getCardsInDeck().isEmpty()) {
                deck.discardCard(deck.drawCard());
            } else {
                deck.shuffleAll();
            }
        }
    }

    public void undo() {}
}
