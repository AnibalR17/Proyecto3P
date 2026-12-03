package com.ara.audiovisual.servicio;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria por usuario. */
public final class Seguridad {
    private static final int ITERACIONES = 210_000;
    private static final int BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Seguridad() { }

    public static byte[] nuevaSal() {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        return sal;
    }

    public static byte[] hash(char[] clave, byte[] sal) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, ITERACIONES, BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 no disponible", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static boolean verificar(char[] clave, byte[] sal, byte[] esperado) {
        return MessageDigest.isEqual(hash(clave, sal), esperado);
    }

    public static void validarClave(char[] clave) {
        if (clave == null || clave.length < 8) {
            throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres.");
        }
        boolean letra = false;
        boolean numero = false;
        for (char c : clave) {
            if (Character.isLetter(c)) letra = true;
            if (Character.isDigit(c)) numero = true;
        }
        if (!letra || !numero) {
            throw new ReglaNegocioException("La contraseña debe combinar letras y números.");
        }
    }
}
