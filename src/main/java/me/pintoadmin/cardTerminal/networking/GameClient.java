package me.pintoadmin.cardTerminal.networking;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Connection from a remote player to a {@link GameServer}. Incoming messages that decode and match
 * the protocol version are handed to the listener on a background reader thread; server errors are
 * logged and not forwarded.
 */
public class GameClient<M extends GameProtocol.Message> {
    private final String name;
    private final Class<M> messageClass;
    private final Consumer<M> listener;
    private final Socket socket;
    private final BufferedWriter out;

    public GameClient(
            String name, String host, int port, Class<M> messageClass, Consumer<M> listener) {
        this.name = name;
        this.messageClass = messageClass;
        this.listener = listener;
        try {
            socket = new Socket(host, port);
            out =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    socket.getOutputStream(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not connect to " + name + " server " + host + ":" + port, e);
        }
        Thread reader = new Thread(this::readMessages, name + " server connection");
        reader.setDaemon(true);
        reader.start();
    }

    public void send(M message) {
        try {
            synchronized (out) {
                out.write(GameProtocol.encode(message));
                out.newLine();
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Could not send action to " + name + " server: " + e.getMessage());
        }
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("Could not close " + name + " server connection: " + e.getMessage());
        }
    }

    private void readMessages() {
        try (BufferedReader in =
                new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                receive(line);
            }
        } catch (IOException e) {
            if (!socket.isClosed()) {
                System.err.println("Lost connection to " + name + " server: " + e.getMessage());
            }
        }
    }

    private void receive(String line) {
        M message;
        try {
            message = GameProtocol.decode(line, messageClass);
        } catch (JsonProcessingException e) {
            System.err.println("Received invalid JSON from " + name + " server: " + e.getMessage());
            return;
        }
        if (!message.hasSupportedVersion()) {
            System.err.println("Unsupported " + name + " protocol version: " + message.version);
            return;
        }
        if (GameProtocol.TYPE_ERROR.equals(message.type)) {
            System.err.println(name + " server rejected request: " + message.error);
            return;
        }
        listener.accept(message);
    }
}
