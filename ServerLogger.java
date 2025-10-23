import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ServerLogger {
    private static final Object lock = new Object();
    private static final String log_file = "server.log";
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");

    public ServerLogger() {
        File file = new File(log_file);
        if (!file.exists()) {
            System.out.println("File not found. Creating one");
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void log(String message) {
        String timeStamp = "[" + LocalDateTime.now().format(formatter) + "]";
        String fullMessage = timeStamp + message;

        synchronized (lock) {
            try (BufferedWriter writter = new BufferedWriter(new FileWriter(log_file, true))) {
                writter.write(fullMessage);
                writter.newLine();
            } catch (IOException e) {
                System.err.println("Failed to write log: " + e.getMessage());
            }
        }
    }

}