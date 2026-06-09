package util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class JWTUtil {
    private static final String SECRET = "zoho_cab_booking_secure_secret_key_2026";
    private static final long TOKEN_LIFETIME_MS = 15L * 60L * 1000L; // 15 minutes access token lifetime


    // Generate lightweight HMAC-SHA256 JWT Access Token (15 mins)
    public static String generateToken(String email, String role) {
        try {
            String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            String payload = "{\"email\":\"" + email + "\",\"role\":\"" + role + "\",\"iat\":" + System.currentTimeMillis() + "}";
            
            String encodedHeader = Base64.getUrlEncoder().withoutPadding().encodeToString(header.getBytes(StandardCharsets.UTF_8));
            String encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
            
            String signature = hmacSha256(encodedHeader + "." + encodedPayload, SECRET);
            
            return encodedHeader + "." + encodedPayload + "." + signature;
        } catch (Exception e) {
            return null;
        }
    }

    // Check if token has expired
    private static boolean isTokenExpired(String payload) {
        int iatIndex = payload.indexOf("\"iat\":");
        if (iatIndex == -1) return true;
        int start = iatIndex + 6;
        int end = start;
        while (end < payload.length() && Character.isDigit(payload.charAt(end))) {
            end++;
        }
        try {
            long iat = Long.parseLong(payload.substring(start, end));
            return (System.currentTimeMillis() - iat) > TOKEN_LIFETIME_MS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    // Verify token signature and retrieve the authorized role
    public static String getRoleFromToken(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;
        
        try {
            String encodedHeader = parts[0];
            String encodedPayload = parts[1];
            String signature = parts[2];
            
            // Verify signature cryptographic integrity
            String expectedSignature = hmacSha256(encodedHeader + "." + encodedPayload, SECRET);
            if (!expectedSignature.equals(signature)) {
                return null; // Token has been tampered with!
            }
            
            // Decode payload string
            String payload = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            
            // Check for token expiration
            if (isTokenExpired(payload)) {
                return null; // Token has expired!
            }
            
            // Extract the user role string
            if (payload.contains("\"role\":\"ADMIN\"")) return "ADMIN";
            if (payload.contains("\"role\":\"DRIVER\"")) return "DRIVER";
            if (payload.contains("\"role\":\"SUPPORT\"")) return "SUPPORT";
            if (payload.contains("\"role\":\"USER\"")) return "USER";
            
        } catch (Exception e) {
            return null;
        }
        return null;
    }
    
    // Retrieve user email from token payload
    public static String getEmailFromToken(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;
        try {
            String encodedHeader = parts[0];
            String encodedPayload = parts[1];
            String signature = parts[2];
            
            // Verify signature cryptographic integrity
            String expectedSignature = hmacSha256(encodedHeader + "." + encodedPayload, SECRET);
            if (!expectedSignature.equals(signature)) {
                return null;
            }
            
            String payload = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            
            // Check for token expiration
            if (isTokenExpired(payload)) {
                return null;
            }
            
            // Simple parsing to extract email string
            int emailIndex = payload.indexOf("\"email\":\"");
            if (emailIndex != -1) {
                int start = emailIndex + 9;
                int end = payload.indexOf("\"", start);
                return payload.substring(start, end);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }




    private static String hmacSha256(String data, String key) throws Exception {
        Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
        SecretKeySpec secret_key = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256_HMAC.init(secret_key);
        byte[] hash = sha256_HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    public static String getJwtToken(HttpServletRequest req){
        if(req.getCookies()==null) return null;
        for(Cookie c :req.getCookies()){
            if(c.getName().equals("jwt_auth")){
                return c.getValue();
            }
        }
        return null;
    }

    // Shared identity resolver: parses session cookies and queries database
    public static model.User getAuthenticatedUser(HttpServletRequest req) {
        String token = getJwtToken(req);
        if (token == null) return null;
        String email = getEmailFromToken(token);
        if (email == null) return null;
        try {
            return new dao.UserDAO().findUser(email);
        } catch (Exception e) {
            return null;
        }
        
    }

    // Shared JSON escaping utility
    public static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    // Centralized JSON response helper
    public static void sendJson(HttpServletResponse resp, int status, String body) throws java.io.IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("utf-8");
        resp.getWriter().write(body);
    }
}
