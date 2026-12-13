package me.pintoadmin.cardTerminal.networking;

import java.util.*;
import me.pintoadmin.cardTerminal.*;
import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;

public class UnoProtocol extends GameProtocol {
    public static final int VERSION = 1;

    private UnoProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<CardData> hand;
        public CardData topDiscard;
        public int currentPlayer;
        public boolean[] remotePlayers;
        public String state;
        public Integer[] cardAmounts;
        public int startingPlayer;
        public boolean waitingForWild;
        public int[] wonDeals;
        public boolean[] calling;

        public Integer cardIndex;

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

        public UnoCard toCard() {
            if (rank == null || color == null) {
                throw new IllegalArgumentException("Card data must include rank and color");
            }
            return new UnoCard(UnoCard.Rank.valueOf(rank), UnoCard.Color.valueOf(color));
        }
    }
}
