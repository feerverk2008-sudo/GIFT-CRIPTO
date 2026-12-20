package com.venice.locker;

import java.security.MessageDigest;

/** Хранит только соль и SHA-256(соль+пароль). */
public final class Vault {
    private static final String SALT = "21bfcabe7031b2dc";
    private static final String HASH = "9695c7834ca62d9f7b4989d97df86e357fcb1844b3c020dd2dc202d2d0701c5f";

    public static boolean check(String pw) {
        if (pw == null) return false;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(SALT.getBytes("UTF-8"));
            byte[] d = md.digest(pw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b & 0xff));
            return sb.toString().equals(HASH);
        } catch (Exception e) {
            return false;
        }
    }
}
