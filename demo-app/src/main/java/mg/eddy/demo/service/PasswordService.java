package mg.eddy.demo.service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordService {

    private static final int ITERATIONS = 120000;

    private PasswordService() {}

    public static String hash(String password) {
        if (password == null || password.isEmpty()) throw new IllegalArgumentException(
            "Le mot de passe est requis."
        );
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + encode(password, salt);
    }

    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split(":", 2);
        if (parts.length != 2) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            return MessageDigest.isEqual(
                Base64.getDecoder().decode(parts[1]),
                Base64.getDecoder().decode(encode(password, salt))
            );
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String encode(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
        try {
            return Base64.getEncoder().encodeToString(
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded()
            );
        } catch (Exception e) {
            throw new IllegalStateException("Hachage indisponible", e);
        } finally {
            spec.clearPassword();
        }
    }
}
