package me.pintoadmin.cardTerminal.games.pyramid;

import me.pintoadmin.cardTerminal.*;

public class PyramidMove {
    private final Pyramid pyramid;
    private final Card[][] stock;
    private final Type type;
    private final Integer[] firstCard;
    private final Integer[] secondCard;

    public enum Type {
        PAIR,
        DRAW
    }

    public PyramidMove(Pyramid pyramid, Type type, Integer[] firstCard, Integer[] secondCard) {
        this.pyramid = pyramid;
        stock = pyramid.stock;
        this.type = type;
        this.firstCard = firstCard;
        this.secondCard = secondCard;
    }

    public void execute() {
        if (type == Type.PAIR) {
            if (stock[firstCard[0]][firstCard[1]].getRank().toInt()
                            + stock[secondCard[0]][secondCard[1]].getRank().toInt()
                    == 13) {
                stock[firstCard[0]][firstCard[1]] = null;
                stock[secondCard[0]][secondCard[1]] = null;
            }
        }
    }

    public void undo() {}
}
