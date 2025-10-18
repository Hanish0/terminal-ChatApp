import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    public static void main(String[] args) {
        int port = 8080;
        try (
                ServerSocket server = new ServerSocket(port);
                Socket client = server.accept();
                PrintWriter out = new PrintWriter(client.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                BufferedReader consoleInput = new BufferedReader(new InputStreamReader(System.in));) {
            System.out.println("Server stated on port :" + port);
            System.out.println("client connected =" + client.getInetAddress());

            String clientMessage, serverMessage;
            while (true) {
                // recevive from client
                clientMessage = in.readLine();
                if (clientMessage == null || clientMessage.equalsIgnoreCase("exit")) {
                    System.out.println("client dissconnected");
                    break;
                }
                System.out.println("client: "+clientMessage);

                // send response
                System.out.println("you: ");
                serverMessage = consoleInput.readLine();
                out.println(serverMessage);

                if (serverMessage.equalsIgnoreCase("exit")) {
                    System.out.println("chat ended");
                    break;
                }

            }
        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
    }
}