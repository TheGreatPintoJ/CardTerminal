package me.pintoadmin.cardTerminal.networking;

import me.pintoadmin.cardTerminal.games.multiplayer.uno.*;

public class UnoServer extends GameServer<UnoProtocol.Message> {
    public UnoServer(int port, UnoEngine engine) {
        super("Uno", port, 4, UnoProtocol.Message.class);
    }

    @Override
    protected UnoProtocol.Message newMessage() {
        return null;
    }

    @Override
    protected UnoProtocol.Message createSnapshot(int player) {
        return null;
    }

    @Override
    protected void handleMessage(GameServer<UnoProtocol.Message>.Client client, UnoProtocol.Message message) {

    }

    public void updateClients(){

    }
}
