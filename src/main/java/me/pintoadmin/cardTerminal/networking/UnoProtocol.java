package me.pintoadmin.cardTerminal.networking;

import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;

import java.util.*;

public class UnoProtocol extends GameProtocol {
    public static final int VERSION = 1;

    private UnoProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<CardData> hand;
        public CardData topCard;
        public int currentPlayer;
        public boolean[] remotePlayers;
        public String gameState;
        public Integer[] cardAmounts;

        public Message() {}

        public Message(String type) {
            this.type = type;
        }

        @Override
        public int protocolVersion() {
            return VERSION;
        }
    }

    public static class CardData {
        public String color;
        public String rank;

        public CardData() {}

        public CardData(UnoCard card) {
            color = card.getColor().name();
            rank = card.getRank().name();
        }

        public Card toCard() {
            if (rank == null || color == null) {
                throw new IllegalArgumentException("Card data must include rank and color");
            }
            return new Card(Card.Rank.valueOf(rank), Card.Suit.valueOf(color));
        }
    }
}
