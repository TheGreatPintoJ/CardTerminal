package me.pintoadmin.cardTerminal.networking;

import java.util.*;

public final class TrashProtocol extends GameProtocol {
    public static final int VERSION = 1;

    private TrashProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<CardData[]> stocks;
        public int currentPlayer;
        public int startingPlayer;
        public int players;
        public String state;
        public Map<Integer, Integer> progress = new HashMap<>();
        public Integer cardIndex;
        public CardData holdingCard;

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
