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
    private static final AuthManager authManager = new AuthManager();

    public static void main(String[] args) {
        System.out.println("Server started on port " + PORT);
        ServerLogger.log("Server started on port " + PORT);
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
                                ServerLogger.log("Server shutting down by admin command.");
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
                ServerLogger.log("Client connected from " + clientSocket.getInetAddress());

                ClientHandler newClient = new ClientHandler(clientSocket, authManager);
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
                client.sendMessage(sender == null ? message
                        : "client #" + sender.getClientId() + " " + sender.username + ": " + message);
            }
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        if (!isShuttingDown) {
            System.out.println("client #" + client.getClientId() + " " + client.username + " disconnected");
            ServerLogger.log("User #" + client.getClientId() + " " + client.username + " disconnected.");

        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final PrintWriter out;
        private final BufferedReader in;
        private static int idCounter = 0;
        private final int clientId;
        private String username;
        private final AuthManager authManager;

        public ClientHandler(Socket socket, AuthManager authManager) throws IOException {
            this.socket = socket;
            this.clientId = ++idCounter;
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.authManager = authManager;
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

                while (true) {
                    sendMessage("1.Register                 2.Login");
                    String choice = in.readLine();
                    if (choice.equals("1")) {
                        sendMessage("Enter new username :");
                        String uname = in.readLine();
                        sendMessage("Enter new password :");
                        String password = in.readLine();
                        if (authManager.registerUser(uname, password)) {
                            this.username = uname;
                            sendMessage("Registration successful. You are now logged in.");
                            ServerLogger.log("User " + this.username + " registered");
                            break;
                        } else {
                            sendMessage("Registration failed. Try again.");
                            ServerLogger.log("Failed registration attempt");
                        }

                    } else if (choice.equals("2")) {
                        sendMessage("Enter  username :");
                        String uname = in.readLine();
                        sendMessage("Enter  password :");
                        String password = in.readLine();
                        if (authManager.validateCreds(uname, password)) {
                            this.username = uname;
                            sendMessage("Login Successful. ");
                            ServerLogger.log("User " + this.username + " logged in.");
                            break;
                        } else {
                            sendMessage("Invalid credentials. Try again.");
                            ServerLogger.log("Failed login attempt for username: " + uname);
                        }
                    } else {
                        sendMessage("Invalid choice. Please enter 1 or 2.");
                    }

                }

                sendMessage("Welcome! client #" + clientId + " " + username);
                String message;
                while ((message = in.readLine()) != null) {
                    message = message.trim();
                    if (message.startsWith("/")) {
                        if (message.equalsIgnoreCase("/quit")) {
                            sendMessage("Goodbye!");
                            break;

                        } else if (message.equalsIgnoreCase("/users")) {
                            sendMessage("Online Users: ");
                            for (ClientHandler client : clients) {
                                sendMessage("#" + client.getClientId() + " " + client.username);
                            }
                            sendMessage(" ");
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
                                    client.sendMessage("[Private] from #" + this.getClientId() + " " + this.username
                                            + ": " + privateMsg);
                                    ServerLogger.log("User " + this.username + "->" + "[Private to #" + targetId + "]: "
                                            + privateMsg);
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
                            ServerLogger.log("User " + this.username + " sent unknown command: " + message);
                        }
                        continue;
                    }
                    System.out.println("#" + clientId + " " + username + ": " + message);
                    ServerLogger.log("User " + this.username + " -> [Broadcast]: " + message);
                    Server.broadcast(message, this);
                }
            } catch (IOException e) {
                if (!isShuttingDown) {
                    System.out.println("connection error with client #" + clientId);
                    ServerLogger.log(
                            "Connection error with client #" + clientId + " (" + username + "): " + e.getMessage());
                }
            } finally {
                closeConnection();
            }
        }
    }
}
