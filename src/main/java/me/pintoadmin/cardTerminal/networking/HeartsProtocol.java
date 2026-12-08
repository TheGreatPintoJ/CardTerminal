package me.pintoadmin.cardTerminal.networking;

import java.util.*;

public final class HeartsProtocol extends GameProtocol {
    public static final int VERSION = 1;

    private HeartsProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<CardData> hand;
        public List<CardData> playedCards;
        public int currentPlayer;
        public int startingPlayer;
        public boolean[] remotePlayers;
        public String gameState;
        public int[] scores;
        public boolean heartsBroken;
        public String activeSuit;
        public int deal;
        public int trick;
        public Map<Integer, List<CardData>> wonTricks = new HashMap<>();
        public int[] cardCounts;
        public Integer cardIndex;
        public int[] cardIndices;

        public Message() {}

        public Message(String type) {
            this.type = type;
        }

        @Override
        public int protocolVersion() {
            return VERSION;
        }
    }
}
