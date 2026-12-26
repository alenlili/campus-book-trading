package com.campus.common.utils;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class Passwords {
    private Passwords() {}
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;

    public static String hash(String password) {
        if (password == null || password.length() < 6 || password.length() > 128 || password.isBlank()) {
            throw new IllegalArgumentException("密码长度应在 6 至 128 位之间");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return "pbkdf2$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(derive(password, salt, ITERATIONS));
    }

    public static boolean matches(String password, String encoded) {
        if (password == null || password.length() > 128 || encoded == null) return false;
        String[] fields = encoded.split("\\$");
        if (fields.length != 4 || !"pbkdf2".equals(fields[0])) return false;
        try {
            int rounds = Integer.parseInt(fields[1]);
            if (rounds < 100_000 || rounds > 1_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(fields[2]);
            return MessageDigest.isEqual(Base64.getDecoder().decode(fields[3]), derive(password, salt, rounds));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("密码处理失败", e);
        } finally {
            spec.clearPassword();
        }
    }
}
