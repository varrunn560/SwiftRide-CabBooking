package util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class PasswordUtil {
    private static final String SALT = "Zo%h0#S3cr3t";

    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashed = md.digest((password + SALT).getBytes());
            StringBuilder sb = new StringBuilder();

            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }

            return sb.toString();
        }catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Password hashing failed");
        }
    }

    public static String hashPassword(String password) {
        return hash(password);
    }

    public static boolean verifyPassword(String password, String hashedPassword) {
        return hash(password).equals(hashedPassword);
    }
}
