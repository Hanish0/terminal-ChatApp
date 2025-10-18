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

    public static void main(String[] args) {
        System.out.println("Server started on port " + PORT);
        try (
                ServerSocket server = new ServerSocket(PORT);) {
            new Thread(() -> {
                try (BufferedReader consolReader = new BufferedReader(new InputStreamReader(System.in))) {
                    String input;
                    while ((input = consolReader.readLine()) != null) {
                        if (input.equalsIgnoreCase("exit")) {
                            System.out.println("Shutting down server ....");
                            System.exit(0);
                        }
                        broadcast("[Server]: " + input, null);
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
        System.out.println("client #" + client.getClientId() + " disconnected");
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final PrintWriter out;
        private final BufferedReader in;
        private static int idcounter = 0;
        private final int clientId;

        public ClientHandler(Socket socket) throws IOException {
            this.socket = socket;
            this.clientId = ++idcounter;
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        }

        public int getClientId() {
            return clientId;
        }

        public void sendMessage(String message) {
            out.println(message);
        }

        @Override
        public void run() {
            try {
                sendMessage("Wellcome! client #" + clientId);
                String message;
                while ((message = in.readLine()) != null) {
                    if (message.equalsIgnoreCase("exit")) {
                        break;
                    }
                    System.out.println("client " + clientId + ": " + message);
                    Server.broadcast(message, this);
                }
            } catch (IOException e) {
                System.out.println("connection error with client #" + clientId);
            } finally {
                try {
                    socket.close();
                } catch (IOException e) {
                    System.err.println(e.getMessage());
                }
                Server.removeClient(this);
            }
        }
    }
}
