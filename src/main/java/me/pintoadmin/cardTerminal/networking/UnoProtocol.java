package me.pintoadmin.cardTerminal.networking;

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
