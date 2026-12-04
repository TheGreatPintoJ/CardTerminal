package me.pintoadmin.cardTerminal.games.pyramid;

import java.util.*;
import java.util.function.*;
import me.pintoadmin.cardTerminal.*;

public class PyramidMove {
    private final Pyramid pyramid;
    private final Card[][] stock;
    private final Deck deck;
    private final Type type;
    private final Integer[] firstCard;
    private final Integer[] secondCard;
    private final Card[] removedCards = new Card[2];

    private final List<Card> oldDiscard = new LinkedList<>();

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
                removedCards[0] = first;
                stock[firstCard[0]][firstCard[1]] = null;
            }
        } else if (type == Type.PAIR) {
            if (first == null) {
                if (deck.getTopDiscard() != null && second != null) {
                    if (deck.getTopDiscard().getRank().toInt() + second.getRank().toInt() == 13) {
                        deck.removeTopDiscard();
                        removedCards[1] = second;
                        stock[secondCard[0]][secondCard[1]] = null;
                    }
                }
            } else {
                if (first.getRank().toInt() + second.getRank().toInt() == 13) {
                    removedCards[0] = first;
                    removedCards[1] = second;
                    stock[firstCard[0]][firstCard[1]] = null;
                    stock[secondCard[0]][secondCard[1]] = null;
                }
            }
        } else if (type == Type.DRAW) {
            if (!deck.getCardsInDeck().isEmpty()) {
                deck.discardCard(deck.drawCard());
            } else {
                oldDiscard.clear();
                oldDiscard.addAll(deck.restartAll());
                pyramid.deckCycles++;
            }
        }
    }

    public void undo() {
        if (type == Type.SINGLE) {
            if (firstCard != null) stock[firstCard[0]][firstCard[1]] = removedCards[0];
            else deck.addTopDeck(removedCards[0]);
        } else if (type == Type.PAIR) {
            if (firstCard != null) stock[firstCard[0]][firstCard[1]] = removedCards[0];
            else deck.addTopDeck(removedCards[0]);
            stock[secondCard[0]][secondCard[1]] = removedCards[1];
        } else if (type == Type.DRAW) {
            Card card = deck.getTopDiscard();
            if (card == null) {
                oldDiscard.forEach(deck::discardCard);
            } else {
                deck.addTopDeck(card);
                deck.removeTopDiscard();
                pyramid.deckCycles--;
            }
        }
    }
}
