import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {
    private static final int PORT = 8080;
    private static final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private static volatile boolean isShuttingDown = false;

    public static void main(String[] args) {
        System.out.println("Server started on port " + PORT);
        try (
                ServerSocket server = new ServerSocket(PORT);) {
            new Thread(() -> {
                try (BufferedReader consolReader = new BufferedReader(new InputStreamReader(System.in))) {
                    String input;
                    while ((input = consolReader.readLine()) != null) {
                        if (input.isEmpty())
                            continue;
                        if (input.startsWith("/")) {
                            if (input.equalsIgnoreCase("/quit")) {
                                isShuttingDown = true;
                                System.out.println("Shutting down server ....");
                                for (ClientHandler client : clients) {
                                    client.sendMessage("Server is shutting down. Disconnecting");
                                    client.closeConnection();
                                }
                                System.exit(0);
                            } else if (input.equalsIgnoreCase("/users")) {
                                System.out.println("Online Users: ");
                                for (ClientHandler client : clients) {
                                    System.out.println("#" + client.getClientId() + " ");
                                }
                                System.out.println();

                            } else {
                                System.out.println("Unknown command: " + input);
                            }
                        } else {
                            broadcast("[Server]: " + input, null);

                        }
                    }
                } catch (IOException e) {
                    System.err.println("Error reading Server input: " + e.getMessage());
                }

            }).start();
            while (true) {
                Socket clientSocket = server.accept();
                System.out.println("Client connected " + clientSocket.getInetAddress());

                ClientHandler newClient = new ClientHandler(clientSocket);
                clients.add(newClient);
                new Thread(newClient).start();
            }
        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
    }

    public static void broadcast(String message, ClientHandler sender) {
        for (ClientHandler client : clients) {
            if (client != sender) {
                client.sendMessage(sender == null ? message : "client #" + sender.getClientId() + ": " + message);
            }
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        if (!isShuttingDown) {
            System.out.println("client #" + client.getClientId() + " disconnected");

        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final PrintWriter out;
        private final BufferedReader in;
        private static int idCounter = 0;
        private final int clientId;

        public ClientHandler(Socket socket) throws IOException {
            this.socket = socket;
            this.clientId = ++idCounter;
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        }

        public int getClientId() {
            return clientId;
        }

        public void sendMessage(String message) {
            out.println(message);
        }

        public void closeConnection() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            Server.removeClient(this);
        }

        @Override
        public void run() {
            try {
                sendMessage("Wellcome! client #" + clientId);
                String message;
                while ((message = in.readLine()) != null) {
                    message = message.trim();
                    if (message.startsWith("/")) {
                        if (message.equalsIgnoreCase("/quit")) {
                            sendMessage("Goodbye!");
                            break;

                        } else if (message.equalsIgnoreCase("/users")) {
                            StringBuilder usersList = new StringBuilder("Online users: ");
                            for (ClientHandler client : clients) {
                                usersList.append(client.getClientId()).append(" ");
                            }
                            sendMessage(usersList.toString());
                        } else if (message.startsWith("/pm")) {
                            String[] parts = message.split(" ", 3);
                            if (parts.length < 3 || !parts[1].startsWith("#")) {
                                sendMessage("Usage: /pm #<id> <message>");
                                continue;
                            }
                            int targetId = Integer.parseInt(parts[1].substring(1));
                            String privateMsg = parts[2];
                            boolean found = false;
                            for (ClientHandler client : clients) {
                                if (client.getClientId() == targetId) {
                                    client.sendMessage("[Private] from #" + clientId + ": " + privateMsg);
                                    found = true;
                                    break;
                                }
                            }
                            if (!found) {
                                sendMessage("User #" + targetId + " not found.");
                            }
                            continue;
                        } else if (message.equalsIgnoreCase("/help")) {
                            sendMessage("/quit         Disconnect from server\n" + //
                                    "/users        Show online users\n" + //
                                    "/pm #<id> msg Send private message to user #<id>");
                        } else {
                            sendMessage("Unknown command: " + message);
                        }
                        continue;
                    }
                    System.out.println("client " + clientId + ": " + message);
                    Server.broadcast(message, this);
                }
            } catch (IOException e) {
                if (!isShuttingDown) {
                    System.out.println("connection error with client #" + clientId);

                }
            } finally {
                closeConnection();
            }
        }
    }
}
