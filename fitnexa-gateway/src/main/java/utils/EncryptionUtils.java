package com.fitnexa.utils;

import org.springframework.util.Base64Utils;

import java.nio.charset.StandardCharsets;
import java.security.Key;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EncryptionUtils {

    private static final String ALGORITHM = "AES";
    public static final String SECRET_KEY_USER_TOKEN = "yanshen123456789";

    public static String encryptUserToken(String text) {
        try {
            return encrypt(SECRET_KEY_USER_TOKEN, text);
        } catch (Exception e) {
            log.error("Error in encrypting user token", e);
        }
        return null;
    }

    public static String decryptUserToken(String text) {
        if (null == text) {
            return null;
        }
        try {
            return decrypt(SECRET_KEY_USER_TOKEN, text);
        } catch (Exception e) {
            log.error("Error in decrypting user token", e);
        }
        return null;
    }

    public static String encrypt(String secretKey, String text) throws Exception {
        Key key = generateKey(secretKey);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encryptedBytes = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        return Base64Utils.encodeToString(encryptedBytes);
    }

    public static String decrypt(String secretKey, String encryptedText) throws Exception {
        Key key = generateKey(secretKey);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decryptedBytes = cipher.doFinal(Base64Utils.decodeFromString(encryptedText));
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    private static Key generateKey(String secretKey) {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }
}
