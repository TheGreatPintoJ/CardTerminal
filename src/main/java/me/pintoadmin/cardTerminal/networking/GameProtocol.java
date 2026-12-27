package me.pintoadmin.cardTerminal.networking;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.pintoadmin.cardTerminal.Card;

/**
 * Shared wire format for networked games: newline-delimited JSON messages. Each game defines its
 * own {@link Message} subclass carrying its payload fields.
 */
public class GameProtocol {
    /** Version of the base envelope. Games override {@link Message#protocolVersion()}. */
    public static final int VERSION = 1;

    /** Built-in message types understood by every game. */
    public static final String TYPE_ERROR = "error";

    public static final String TYPE_GAME_STATE = "gameState";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    protected GameProtocol() {}

    public static String encode(Message message) throws JsonProcessingException {
        return MAPPER.writeValueAsString(message);
    }

    public static <M extends Message> M decode(String line, Class<M> type)
            throws JsonProcessingException {
        return MAPPER.readValue(line, type);
    }

    /** Base envelope. Subclasses add game-specific fields as public members. */
    public static class Message {
        public String type;
        public int version;
        public String error;

        public Message() {
            version = protocolVersion();
        }

        /** The payload version this message class speaks; override to version a game protocol. */
        @JsonIgnore
        public int protocolVersion() {
            return VERSION;
        }

        @JsonIgnore
        public boolean hasSupportedVersion() {
            return version == protocolVersion();
        }
    }

    public static class CardData {
        public String suit;
        public String rank;
        public boolean faceup;

        public CardData() {}

        public CardData(Card card) {
            suit = card.getSuit().name();
            rank = card.getRank().name();
            faceup = card.isFaceup();
        }

        public Card toCard() {
            if (rank == null || suit == null) {
                throw new IllegalArgumentException("Card data must include rank and suit");
            }
            Card c;
            if (faceup) {
                c = new Card(Card.Rank.valueOf(rank), Card.Suit.valueOf(suit));
            } else {
                c = new Card(null, null);
            }
            c.setFlipped(faceup);
            return c;
        }
    }
}
