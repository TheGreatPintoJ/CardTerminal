package me.pintoadmin.cardTerminal.networking;

import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;

public class UnoServer extends GameServer<UnoProtocol.Message> {
    private final UnoEngine engine;

    public UnoServer(int port, UnoEngine engine) {
        super("Uno", port, 4, UnoProtocol.Message.class);
        this.engine = engine;
        start();
    }

    @Override
    protected UnoProtocol.Message newMessage() {
        return new UnoProtocol.Message();
    }

    @Override
    protected UnoProtocol.Message createSnapshot(int player) {
        UnoProtocol.Message message = new UnoProtocol.Message();
        synchronized (engine) {
            message.playerIndex = player;
            message.hand =
                    engine.getCards(player).stream().map(UnoProtocol.CardData::new).toList();
            message.topCard = new UnoProtocol.CardData(engine.getTopCard());
            message.currentPlayer = engine.getCurrentPlayerTurn();
            message.remotePlayers = engine.getRemotePlayers();
            message.gameState = engine.getState().name();
            message.cardAmounts = engine.getCardAmounts();
        }
        return message;
    }

    @Override
    protected void handleMessage(GameServer<UnoProtocol.Message>.Client client, UnoProtocol.Message message) {

    }

    public void updateClients(){

    }
}
