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
                Socket echo = new Socket(hostName, port);
                PrintWriter out = new PrintWriter(echo.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(echo.getInputStream()));
                BufferedReader stdIn = new BufferedReader(new InputStreamReader(System.in));) {
            System.out.println("connected to server at " + hostName + ":" + port);
            String userInput;
            while ((userInput = stdIn.readLine()) != null) {
                out.println(userInput);
                if (userInput.equalsIgnoreCase("exit")) {
                    break;
                }
                String response = in.readLine();
                if (response == null || response.equalsIgnoreCase("exit")) {
                    System.out.println("server disconnected");
                    break;
                }
                System.out.println("Server: "+response);
            }
        } catch (IOException e) {
            System.out.println("something went wrong");
            System.exit(1);
        }
    }
}