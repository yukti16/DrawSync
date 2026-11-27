
package com.drawsync;

import java.io.*;
import java.net.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class NetworkManager {

    private static final int PORT = 5000;
    private static final int CONNECTION_TIMEOUT = 5000;

    private ServerSocket serverSocket;
    private Socket clientSocket;
    private PrintWriter clientOut;

    private volatile boolean serverRunning = false;
    private volatile boolean closed = false;

    private final AtomicBoolean connected = new AtomicBoolean(false);

    private final Set<ClientHandler> clients =
            ConcurrentHashMap.newKeySet();

    private Consumer<String> messageListener;

    // Start server and connect host to itself
    public synchronized void startHost(
            Consumer<String> listener) throws IOException {

        if (serverRunning || connected.get()) {
            throw new IOException("This application is already connected.");
        }

        messageListener = listener;
        closed = false;

        try {
            serverSocket = new ServerSocket(PORT);
            serverRunning = true;

            Thread serverThread = new Thread(
                    this::acceptClients,
                    "DrawSync-Server"
            );

            serverThread.setDaemon(true);
            serverThread.start();

            // Host joins its own server
            connectToServer("127.0.0.1", listener);

        } catch (IOException e) {
            close();
            throw new IOException(
                    "Could not start server on port " + PORT +
                    ". The port may already be in use.\n" +
                    e.getMessage(), e
            );
        }
    }

    // Connect to another computer
    public synchronized void connectToServer(
            String host,
            Consumer<String> listener) throws IOException {

        if (connected.get()) {
            throw new IOException("Already connected to a server.");
        }

        if (host == null || host.trim().isEmpty()) {
            throw new IOException("Host IP address cannot be empty.");
        }

        host = host.trim();

        messageListener = listener;
        closed = false;

        Socket newSocket = new Socket();

        try {
            newSocket.connect(
                    new InetSocketAddress(host, PORT),
                    CONNECTION_TIMEOUT
            );

            newSocket.setKeepAlive(true);
            newSocket.setTcpNoDelay(true);

            PrintWriter output = new PrintWriter(
                    new OutputStreamWriter(
                            newSocket.getOutputStream(),
                            "UTF-8"
                    ),
                    true
            );

            clientSocket = newSocket;
            clientOut = output;
            connected.set(true);

            Thread receiveThread = new Thread(
                    () -> receiveMessages(newSocket),
                    "DrawSync-Receiver"
            );

            receiveThread.setDaemon(true);
            receiveThread.start();

        } catch (IOException e) {

            try {
                newSocket.close();
            } catch (IOException ignored) {
            }

            connected.set(false);

            throw new IOException(
                    "Unable to connect to " + host +
                    " on port " + PORT +
                    ". Check the IP address and make sure the host is running.",
                    e
            );
        }
    }

    // Receive messages from server
    private void receiveMessages(Socket socket) {

        try {
            BufferedReader input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            "UTF-8"
                    )
            );

            String message;

            while ((message = input.readLine()) != null) {

                if (messageListener != null) {
                    messageListener.accept(message);
                }
            }

        } catch (IOException e) {

            if (!closed) {
                System.out.println(
                        "Connection lost: " + e.getMessage()
                );
            }

        } finally {

            if (socket == clientSocket) {
                connected.set(false);
            }

            try {
                socket.close();
            } catch (IOException ignored) {
            }

            System.out.println("Server connection closed.");
        }
    }

    // Accept incoming users
    private void acceptClients() {

        while (serverRunning) {

            try {
                Socket socket = serverSocket.accept();

                socket.setKeepAlive(true);
                socket.setTcpNoDelay(true);

                ClientHandler client = new ClientHandler(socket);
                clients.add(client);

                Thread thread = new Thread(
                        client,
                        "DrawSync-ClientHandler"
                );

                thread.setDaemon(true);
                thread.start();

                System.out.println(
                        "User connected: " +
                        socket.getInetAddress().getHostAddress()
                );

            } catch (SocketException e) {

                if (serverRunning) {
                    System.out.println(
                            "Server socket error: " + e.getMessage()
                    );
                }

                break;

            } catch (IOException e) {

                if (serverRunning) {
                    System.out.println(
                            "Could not accept client: " + e.getMessage()
                    );
                }
            }
        }

        System.out.println("Server stopped accepting connections.");
    }

    // Send drawing message
    public synchronized void sendMessage(String message) {

        if (message == null || message.isEmpty()) {
            return;
        }

        if (clientOut == null || !connected.get()) {
            return;
        }

        clientOut.println(message);

        if (clientOut.checkError()) {
            System.out.println("Message sending failed.");
            connected.set(false);
        }
    }

    // Broadcast message to all users except sender
    private void broadcast(
            String message,
            ClientHandler sender) {

        for (ClientHandler client : clients) {

            if (client != sender) {
                client.send(message);
            }
        }
    }

    // Handle each connected user
    private class ClientHandler implements Runnable {

        private final Socket socket;
        private PrintWriter output;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {

            try {
                BufferedReader input = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                "UTF-8"
                        )
                );

                output = new PrintWriter(
                        new OutputStreamWriter(
                                socket.getOutputStream(),
                                "UTF-8"
                        ),
                        true
                );

                String message;

                while ((message = input.readLine()) != null) {
                    broadcast(message, this);
                }

            } catch (IOException e) {

                System.out.println(
                        "Client disconnected: " + e.getMessage()
                );

            } finally {

                clients.remove(this);

                try {
                    socket.close();
                } catch (IOException ignored) {
                }

                System.out.println("Client connection removed.");
            }
        }

        synchronized void send(String message) {

            if (output != null && !socket.isClosed()) {

                output.println(message);

                if (output.checkError()) {
                    System.out.println(
                            "Could not send message to a client."
                    );
                }
            }
        }
    }

    // Close all connections
    public synchronized void close() {

        closed = true;
        serverRunning = false;
        connected.set(false);

        if (clientOut != null) {
            clientOut.close();
            clientOut = null;
        }

        if (clientSocket != null) {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.out.println(
                        "Error closing client: " + e.getMessage()
                );
            }

            clientSocket = null;
        }

        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                System.out.println(
                        "Error closing server: " + e.getMessage()
                );
            }

            serverSocket = null;
        }

        for (ClientHandler client : clients) {

            try {
                client.socket.close();
            } catch (IOException e) {
                System.out.println(
                        "Error closing client connection: " +
                        e.getMessage()
                );
            }
        }

        clients.clear();

        System.out.println("DrawSync network connections closed.");
    }
}
