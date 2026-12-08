package me.pintoadmin.cardTerminal.networking;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative host for a networked game. Player 0 is the host (playing locally); remote clients
 * are assigned the free seats {@code 1..playerCount-1} as they connect.
 *
 * <p>Subclasses describe the game: how to build a per-player snapshot ({@link
 * #createSnapshot(int)}) and how to apply a client's request ({@link #handleMessage(Client,
 * GameProtocol.Message)}). Call {@link #start()} at the end of the subclass constructor, once its
 * own fields are ready, to begin accepting connections.
 */
public abstract class GameServer<M extends GameProtocol.Message> {
    public static final int HOST_PLAYER = 0;

    private final String name;
    private final int port;
    private final int playerCount;
    private final Class<M> messageClass;
    private final ServerSocket serverSocket;
    private final ConcurrentHashMap<Client, Integer> clients = new ConcurrentHashMap<>();

    private Thread acceptThread;

    protected GameServer(String name, int port, int playerCount, Class<M> messageClass) {
        this.name = name;
        this.port = port;
        this.playerCount = playerCount;
        this.messageClass = messageClass;
        try {
            serverSocket = new ServerSocket(port);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not start " + name + " server on port " + port, e);
        }
    }

    // ---- Game hooks -------------------------------------------------------------------------

    /** A new, empty message of this game's type. */
    protected abstract M newMessage();

    /** The full game state as seen by {@code player}; its type is set to {@code gameState}. */
    protected abstract M createSnapshot(int player);

    /**
     * Applies a validated request from a client. Unknown types should be rejected with {@link
     * #sendError(Client, String)}.
     */
    protected abstract void handleMessage(Client client, M message);

    /** Called after a client takes a seat. Defaults to pushing fresh snapshots to everyone. */
    protected void onClientConnected(int player) {
        broadcastSnapshots();
    }

    /** Called after a client's connection ends and its seat is freed. */
    protected void onClientDisconnected(int player) {}

    // ---- Lifecycle --------------------------------------------------------------------------

    protected final void start() {
        if (acceptThread != null) throw new IllegalStateException("Server already started");
        acceptThread = new Thread(this::acceptLoop, name + " server");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void deinit() {
        try {
            serverSocket.close();
        } catch (IOException e) {
            System.err.println("Could not close " + name + " server: " + e.getMessage());
        }
        clients.keySet().forEach(Client::close);
        if (acceptThread != null) acceptThread.interrupt();
    }

    public int getPort() {
        return port;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    /** Whether a human controls {@code player}: the host, or a connected remote client. */
    public boolean isRemotePlayerConnected(int player) {
        return player == HOST_PLAYER || clients.containsValue(player);
    }

    // ---- Sending ----------------------------------------------------------------------------

    /** Sends each connected client its own snapshot. */
    public void broadcastSnapshots() {
        clients.keySet().forEach(this::sendSnapshot);
    }

    public void broadcast(M message) {
        clients.keySet().forEach(client -> send(client, message));
    }

    /** Broadcasts a payload-less message of the given type. */
    public void broadcastEvent(String type) {
        broadcast(event(type));
    }

    protected M event(String type) {
        M message = newMessage();
        message.type = type;
        return message;
    }

    protected void sendSnapshot(Client client) {
        M message = createSnapshot(client.playerId);
        message.type = GameProtocol.TYPE_GAME_STATE;
        send(client, message);
    }

    protected void sendError(Client client, String error) {
        M message = event(GameProtocol.TYPE_ERROR);
        message.error = error;
        send(client, message);
    }

    protected void send(Client client, M message) {
        try {
            client.send(message);
        } catch (IOException e) {
            System.err.println(
                    "Could not send game data to player "
                            + client.playerId
                            + ": "
                            + e.getMessage());
            client.close();
        }
    }

    // ---- Internals --------------------------------------------------------------------------

    private void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                int player = allocatePlayer();
                if (player < 0) {
                    socket.close();
                    continue;
                }
                Client client = new Client(socket, player);
                clients.put(client, player);
                new Thread(client, name + " client " + player).start();
                onClientConnected(player);
            } catch (SocketException e) {
                if (!serverSocket.isClosed()) {
                    System.err.println(name + " server socket error: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                System.err.println("Could not accept " + name + " client: " + e.getMessage());
            }
        }
    }

    private synchronized int allocatePlayer() {
        for (int player = HOST_PLAYER + 1; player < playerCount; player++) {
            if (!clients.containsValue(player)) return player;
        }
        return -1;
    }

    private void receive(Client client, String line) {
        M message;
        try {
            message = GameProtocol.decode(line, messageClass);
        } catch (JsonProcessingException e) {
            sendError(client, "Invalid JSON message");
            return;
        }
        if (!message.hasSupportedVersion()) {
            sendError(client, "Unsupported protocol version: " + message.version);
            return;
        }
        if (message.type == null) {
            sendError(client, "Message type is required");
            return;
        }
        handleMessage(client, message);
    }

    /** A connected remote player. */
    public final class Client implements Runnable {
        private final Socket socket;
        private final int playerId;
        private volatile BufferedWriter out;

        private Client(Socket socket, int playerId) {
            this.socket = socket;
            this.playerId = playerId;
        }

        public int playerId() {
            return playerId;
        }

        @Override
        public void run() {
            try (BufferedReader in =
                    new BufferedReader(
                            new InputStreamReader(
                                    socket.getInputStream(), StandardCharsets.UTF_8))) {
                out =
                        new BufferedWriter(
                                new OutputStreamWriter(
                                        socket.getOutputStream(), StandardCharsets.UTF_8));
                sendSnapshot(this);

                String line;
                while ((line = in.readLine()) != null) {
                    receive(this, line);
                }
            } catch (IOException e) {
                if (!socket.isClosed()) {
                    System.out.println("Player " + playerId + " disconnected: " + e.getMessage());
                }
            } finally {
                clients.remove(this);
                close();
                onClientDisconnected(playerId);
            }
        }

        private synchronized void send(GameProtocol.Message message) throws IOException {
            if (out == null) return;
            out.write(GameProtocol.encode(message));
            out.newLine();
            out.flush();
        }

        private void close() {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println(
                        "Could not close player " + playerId + " connection: " + e.getMessage());
            }
        }
    }
}
