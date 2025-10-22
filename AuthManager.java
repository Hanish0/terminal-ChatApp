import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AuthManager {
    private static final String users_file = "USERS.txt";
    private final Map<String, String> userCreds = new ConcurrentHashMap<>();
    private final Object fileLock = new Object();

    public AuthManager() {
        loadUsers();
    }

    private void loadUsers() {
        userCreds.clear();
        File file = new File(users_file);
        if (!file.exists()) {
            System.out.println("User file not found. Creating a new one ");
            try {
                file.createNewFile();
            } catch (IOException e) {

                e.printStackTrace();
            }
            return;
        }
        synchronized (fileLock) {
            try (BufferedReader reader = new BufferedReader(new FileReader(users_file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(":");
                    if (parts.length == 2) {
                        String username = parts[0].trim();
                        String hashedPass = parts[1].trim();
                        userCreds.put(username, hashedPass);
                    }
                }
            } catch (IOException e) {
                System.err.println("Error reading file: " + e.getMessage());
            }
        }
    }

    public String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password: " + e.getMessage(), e);
        }
    }

    public boolean validateCreds(String username, String password) {
        if (userCreds.containsKey(username)) {
            String storedHashedPass = userCreds.get(username);
            String hashedInputPass = hashPassword(password);
            return storedHashedPass.equals(hashedInputPass);
        }
        return false;
    }

    public boolean registerUser(String username, String password) {
        String hashedPass = hashPassword(password);
        String existing = userCreds.putIfAbsent(username, hashedPass);
        if (existing != null) {
            System.out.println("Username already exists.");
            return false;
        }

        userCreds.put(username, hashedPass);
        synchronized (fileLock) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(users_file, true))) {
                writer.write(username + ":" + hashedPass);
                writer.newLine();
                System.out.println("User registered successfully");
                return true;
            } catch (IOException e) {
                System.err.println("Error writing into file" + e.getMessage());
                userCreds.remove(username);
                return false;
            }
        }
    }
}