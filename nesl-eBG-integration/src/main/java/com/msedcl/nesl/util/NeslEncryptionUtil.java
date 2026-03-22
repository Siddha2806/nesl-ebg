package com.msedcl.nesl.util;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Random;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

/**
 * NeSL Encryption Utility - Matches eTender Implementation
 * Uses 32-character alphanumeric session key
 */
public class NeslEncryptionUtil {
    
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SESSION_KEY_LENGTH = 32;
    private static final int IV_SIZE = 16;
    
    static {
        Security.addProvider(new BouncyCastleProvider());
    }
    
    /**
     * Generate 32-character alphanumeric session key
     * Matches: eBGAddonEncrypt.generateRandomString()
     */
    public static String generateSessionKey() {
        Random random = new Random();
        StringBuilder builder = new StringBuilder(SESSION_KEY_LENGTH);
        
        for (int i = 0; i < SESSION_KEY_LENGTH; i++) {
            builder.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        
        return builder.toString();
    }
    
    /**
     * Encrypt payload with AES-256-CBC
     * 
     * @param plainText Plain JSON string
     * @param sessionKey 32-character session key
     * @return Base64 encoded ciphertext
     */
    public static String encryptPayloadWithAES(String plainText, String sessionKey) {
        try {
            System.out.println("→ Encrypting payload with AES-256-CBC");
            
            // Session key as bytes (32 bytes)
            byte[] keyBytes = sessionKey.getBytes("UTF-8");
            
            // IV is first 16 characters
            String iv = sessionKey.substring(0, IV_SIZE);
            byte[] ivBytes = iv.getBytes("UTF-8");
            
            System.out.println("  AES Key length: " + keyBytes.length + " bytes");
            System.out.println("  IV length: " + ivBytes.length + " bytes");
            
            // AES-256-CBC with PKCS7Padding
            SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, "AES");
            IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);
            
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS7Padding", "BC");
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec);
            
            byte[] encrypted = cipher.doFinal(plainText.getBytes("UTF-8"));
            String ciphertext = Base64.getEncoder().encodeToString(encrypted);
            
            System.out.println("✓ Payload encrypted, ciphertext length: " + ciphertext.length());
            return ciphertext;
            
        } catch (Exception e) {
            System.out.println("✗ AES Encryption failed: " + e.getMessage());
            throw new RuntimeException("AES encryption failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Decrypt payload with AES-256-CBC
     * 
     * @param ciphertext Base64 encoded ciphertext
     * @param sessionKey 32-character session key
     * @return Decrypted plain text
     */
    public static String decryptPayloadWithAES(String ciphertext, String sessionKey) {
        try {
            System.out.println("→ Decrypting payload with AES-256-CBC");
            
            byte[] encrypted = Base64.getDecoder().decode(ciphertext);
            byte[] keyBytes = sessionKey.getBytes("UTF-8");
            
            // IV is first 16 characters
            String iv = sessionKey.substring(0, IV_SIZE);
            byte[] ivBytes = iv.getBytes("UTF-8");
            
            SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, "AES");
            IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);
            
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS7Padding", "BC");
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec);
            
            byte[] decrypted = cipher.doFinal(encrypted);
            String plainText = new String(decrypted, "UTF-8");
            
            System.out.println("✓ Payload decrypted, length: " + plainText.length());
            return plainText;
            
        } catch (Exception e) {
            System.out.println("✗ AES Decryption failed: " + e.getMessage());
            throw new RuntimeException("AES decryption failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Encrypt session key with NeSL's RSA public key
     * 
     * @param sessionKey 32-character session key
     * @param publicKey NeSL's public key
     * @return Base64 encoded encrypted session key
     */
    public static String encryptSessionKeyWithRSA(String sessionKey, PublicKey publicKey) {
        try {
            System.out.println("→ Encrypting session key with RSA (NeSL public key)");
            
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            
            byte[] encrypted = cipher.doFinal(sessionKey.getBytes("UTF-8"));
            String encryptedSessionId = Base64.getEncoder().encodeToString(encrypted);
            
            System.out.println("✓ Session key encrypted, length: " + encryptedSessionId.length());
            return encryptedSessionId;
            
        } catch (Exception e) {
            System.out.println("✗ RSA Encryption failed: " + e.getMessage());
            throw new RuntimeException("RSA encryption failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Decrypt session key with Client's RSA private key
     * 
     * @param encryptedSessionId Base64 encoded encrypted session key
     * @param privateKey Client's private key
     * @return Decrypted 32-character session key
     */
    public static String decryptSessionKeyWithRSA(String encryptedSessionId, PrivateKey privateKey) {
        try {
            System.out.println("→ Decrypting session key with RSA (Client private key)");
            System.out.println("  Encrypted session ID length: " + encryptedSessionId.length());
            
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            
            byte[] decoded = Base64.getDecoder().decode(encryptedSessionId);
            byte[] decrypted = cipher.doFinal(decoded);
            
            String sessionKey = new String(decrypted, "UTF-8");
            
            System.out.println("✓ Session key decrypted, length: " + sessionKey.length());
            return sessionKey;
            
        } catch (Exception e) {
            System.out.println("✗ RSA Decryption failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("RSA decryption failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Create digital signature with SHA256withRSA
     * 
     * @param data Data to sign
     * @param privateKey Client's private key
     * @return Base64 encoded signature
     */
    public static String signPayload(String data, PrivateKey privateKey) {
        try {
            System.out.println("→ Creating digital signature");
            
            java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(data.getBytes("UTF-8"));
            
            byte[] signatureBytes = signature.sign();
            String digisign = Base64.getEncoder().encodeToString(signatureBytes);
            
            System.out.println("✓ Digital signature created, length: " + digisign.length());
            return digisign;
            
        } catch (Exception e) {
            System.out.println("✗ Digital signature creation failed: " + e.getMessage());
            throw new RuntimeException("Digital signature creation failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Load NeSL's public key from .cer file
     */
    public static PublicKey loadPublicKeyFromCer(String certPath) throws Exception {
        System.out.println("Loading NeSL public key from: " + certPath);
        
        try (FileInputStream fis = new FileInputStream(certPath)) {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            X509Certificate cert = (X509Certificate) cf.generateCertificate(fis);
            
            System.out.println("✓ Certificate loaded: " + cert.getSubjectDN());
            return cert.getPublicKey();
        }
    }
    
    /**
     * Load Client's private key from .pfx file
     */
    public static PrivateKey loadPrivateKeyFromPfx(String pfxPath, String password) throws Exception {
        System.out.println("Loading Client private key from: " + pfxPath);
        
        try (FileInputStream fis = new FileInputStream(pfxPath)) {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            ks.load(fis, password.toCharArray());
            
            String alias = ks.aliases().nextElement();
            System.out.println("✓ Using key alias: " + alias);
            
            return (PrivateKey) ks.getKey(alias, password.toCharArray());
        }
    }
}