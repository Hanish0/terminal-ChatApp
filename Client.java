import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class Client {
    public static void main(String[] args) {
        String hostName = "localhost";
        int port = 8080;

        try (
                Socket socket = new Socket(hostName, port);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                BufferedReader stdIn = new BufferedReader(new InputStreamReader(System.in));) {
            System.out.println("connected to server at " + hostName + ":" + port);

            Thread readerThread = new Thread(() -> {
                try {
                    String serverResponse;
                    while ((serverResponse = in.readLine()) != null) {
                        System.out.println(serverResponse);
                        if (serverResponse.equalsIgnoreCase("Server is shutting down. Disconnecting")){
                            System.exit(0);
                        }

                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from server");
                }

            });

            readerThread.start();

            String userInput;
            while ((userInput = stdIn.readLine()) != null) {
                userInput = userInput.trim();
                out.println(userInput);
                if (userInput.equalsIgnoreCase("/quit")) {
                    break;
                }

            }
            socket.close();
        } catch (IOException e) {
            System.out.println("something went wrong");
            System.exit(1);
        }
    }
}