package me.pintoadmin.cardTerminal.games.gaps;

import com.googlecode.lanterna.*;
import java.util.*;
import me.pintoadmin.cardTerminal.*;

class GapsMove {
    private final Gaps gaps;
    private final Deck deck;
    private final Type type;
    private final Card card;
    private final Integer[] fromLoc;
    private final Integer[] toLoc;
    private LinkedList<LinkedList<Card>> preStock;
    private LinkedList<LinkedList<Card>> postStock;
    private long preShuffleIndex;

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
            preStock = copyStock(gaps.stock);
            preShuffleIndex = deck.getNextShuffleIndex();

            // Per row: keep the run that is in sequence from the ace, pick up everything else.
            // Gaps (nulls) are picked up too, so they get shuffled in with the cards.
            int[] kept = new int[gaps.stock.size()];
            List<Card> pool = new ArrayList<>();
            int ri = 0;
            for (LinkedList<Card> row : gaps.stock) {
                int keep = 1; // column 0 is always the ace
                while (keep < row.size() && Gaps.inSequence(row.get(keep - 1), row.get(keep)))
                    keep++;
                for (int i = keep; i < row.size(); i++) pool.add(row.get(i));
                kept[ri++] = keep;
            }

            Collections.shuffle(pool, new Random(gaps.getSeed() ^ preShuffleIndex));
            deck.setNextShuffleIndex(preShuffleIndex + 1);

            // Deal cards and gaps back into the unlocked positions
            Iterator<Card> dealt = pool.iterator();
            ri = 0;
            for (LinkedList<Card> row : gaps.stock) {
                int finalRi = ri;
                gaps.animations
                        .sequence()
                        .then(() -> gaps.redealAnim = true)
                        .frames(
                                row.size() - kept[finalRi],
                                100,
                                c -> {
                                    Card card = dealt.next();
                                    if (card != null)
                                        card.setTextColor(Main.dimColor(TextColor.ANSI.CYAN, 0.9f));
                                    row.set(kept[finalRi] + c, card);
                                    gaps.resize();
                                })
                        .then(() -> gaps.redealAnim = false)
                        .then(gaps::resize)
                        .start();
                ri++;
            }
            postStock = copyStock(gaps.stock);
        }
    }

    private static LinkedList<LinkedList<Card>> copyStock(LinkedList<LinkedList<Card>> stock) {
        LinkedList<LinkedList<Card>> copy = new LinkedList<>();
        for (LinkedList<Card> row : stock) copy.add(new LinkedList<>(row));
        return copy;
    }

    public void undo() {
        if (type == Type.MOVE) {
            gaps.stock.get(toLoc[0]).set(toLoc[1], null);
            gaps.stock.get(fromLoc[0]).set(fromLoc[1], card);
        } else if (type == Type.REDEAL) {
            gaps.stock.clear();
            gaps.stock.addAll(copyStock(preStock));
            deck.setNextShuffleIndex(preShuffleIndex);
        }
    }

    public void setPostStock(LinkedList<LinkedList<Card>> postStock) {
        this.postStock = postStock;
    }

    public void setPreStock(LinkedList<LinkedList<Card>> preStock) {
        this.preStock = preStock;
    }

    public Type getType() {
        return type;
    }
}
