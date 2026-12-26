package me.pintoadmin.cardTerminal.networking;

import java.util.*;

public class GolfProtocol {
    public static final int VERSION = 1;

    private GolfProtocol() {}

    public static class Message extends GameProtocol.Message {
        public int playerIndex;
        public List<GameProtocol.CardData[]> stocks;
        public int startingPlayer;
        public int players;
        public String state;
        public Integer cardIndex;
        public Map<Integer, Integer> scores;
        public GameProtocol.CardData topDiscard;
        public int deal;
        public int turn;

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
