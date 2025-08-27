package bank.payday.apigateway.security;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

public final class SecretUtil {
    private SecretUtil(){}

    public static byte[] toKeyBytes(String configured){
        if (configured == null) throw new IllegalArgumentException("JWT secret empty");
        String s = configured.trim();
        // önce base64 dene; olmazsa ham kullan
        try { return Base64.getDecoder().decode(s); }
        catch (IllegalArgumentException ignore){ return s.getBytes(StandardCharsets.UTF_8); }
    }

    public static SecretKey hmacKey(byte[] keyBytes){
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    public static String fingerprint(byte[] keyBytes){
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(keyBytes);
            StringBuilder sb = new StringBuilder();
            for(int i=0;i<8;i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (Exception e){ return "err"; }
    }
}