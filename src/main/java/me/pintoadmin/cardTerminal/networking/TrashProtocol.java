package me.pintoadmin.cardTerminal.networking;

import java.util.*;

public final class TrashProtocol extends GameProtocol {
    public static final int VERSION = 1;

    private TrashProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<CardData> stock;
        public int currentPlayer;
        public int startingPlayer;
        public int players;
        public String gameState;
        public int[] scores;
        public Map<Integer, List<CardData>> progress = new HashMap<>();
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
}
