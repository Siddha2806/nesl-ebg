package com.msedcl.nesl.service;

import java.security.PrivateKey;
import java.security.PublicKey;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.msedcl.nesl.model.request.BGDocumentPullRequest;
import com.msedcl.nesl.model.request.NeslEncryptedRequest;
import com.msedcl.nesl.model.response.NeslEncryptedResponse;
import com.msedcl.nesl.util.NeslEncryptionUtil;

@Service
public class NeslEncryptionService {
    
    @Value("${nesl.encryption.nesl-public-cert-path}")
    private String neslPublicCertPath;
    
    @Value("${nesl.encryption.msedcl-pfx-path}")
    private String msedclPfxPath;
    
    @Value("${nesl.encryption.msedcl-pfx-password}")
    private String msedclPfxPassword;
    
    private PublicKey neslPublicKey;
    private PrivateKey msedclPrivateKey;
    
    private ObjectMapper objectMapper = new ObjectMapper();
    
    @PostConstruct
    public void loadKeys() {
        try {
            System.out.println("\n=== Initializing NeSL Encryption Service ===");
            
            // Load NeSL's public key (for encrypting session key)
            neslPublicKey = NeslEncryptionUtil.loadPublicKeyFromCer(neslPublicCertPath);
            System.out.println("✓ NeSL public key loaded from: " + neslPublicCertPath);
            
            // Load MSEDCL's private key (for decrypting response)
            msedclPrivateKey = NeslEncryptionUtil.loadPrivateKeyFromPfx(msedclPfxPath, msedclPfxPassword);
            System.out.println("✓ MSEDCL private key loaded from: " + msedclPfxPath);
            
            System.out.println("✓ Encryption keys loaded successfully\n");
            
        } catch (Exception e) {
            System.err.println("✗ Failed to load encryption keys: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to load encryption keys", e);
        }
    }
    
    public boolean areKeysLoaded() {
        return neslPublicKey != null && msedclPrivateKey != null;
    }
    
    /**
     * Encrypt request for NeSL - Matches eTender implementation
     */
    public NeslEncryptedRequest encryptRequest(BGDocumentPullRequest plainRequest) {
        try {
            System.out.println("\n=== Encrypting Request ===");
            
            // Step 1: Convert request to JSON
            String plainJson = objectMapper.writeValueAsString(plainRequest);
            System.out.println("Plain JSON length: " + plainJson.length());
            
            // Step 2: Generate 32-character alphanumeric session key
            String sessionKey = NeslEncryptionUtil.generateSessionKey();
            System.out.println("Generated session key: " + sessionKey.length() + " chars");
            
            // Step 3: Encrypt payload with AES-256
            String ciphertext = NeslEncryptionUtil.encryptPayloadWithAES(plainJson, sessionKey);
            
            // Step 4: Encrypt session key with NeSL's RSA public key
            String encryptedSessionId = NeslEncryptionUtil.encryptSessionKeyWithRSA(sessionKey, neslPublicKey);
            
            // Step 5: Create digital signature with MSEDCL's private key
            String digisign = NeslEncryptionUtil.signPayload(plainJson, msedclPrivateKey);
            
            System.out.println("✓ Request encryption complete\n");
            
            return new NeslEncryptedRequest(encryptedSessionId, ciphertext, digisign);
            
        } catch (Exception e) {
            System.err.println("✗ Request encryption failed: " + e.getMessage());
            throw new RuntimeException("Failed to encrypt request", e);
        }
    }
    
    /**
     * Decrypt response from NeSL - Matches eTender implementation
     */
    public String decryptResponse(NeslEncryptedResponse encryptedResponse) {
        try {
            System.out.println("\n=== Decrypting Response ===");
            
            String encryptedSessionId = encryptedResponse.getSessionId();
            String ciphertext = encryptedResponse.getCiphertext();
            
            System.out.println("Encrypted sessionId length: " + encryptedSessionId.length());
            System.out.println("Ciphertext length: " + ciphertext.length());
            
            // Step 1: Decrypt session key with MSEDCL's RSA private key
            String sessionKey = NeslEncryptionUtil.decryptSessionKeyWithRSA(encryptedSessionId, msedclPrivateKey);
            System.out.println("Decrypted session key: " + sessionKey.length() + " chars");
            
            // Step 2: Decrypt payload with AES-256
            String decryptedJson = NeslEncryptionUtil.decryptPayloadWithAES(ciphertext, sessionKey);
            
            System.out.println("✓ Response decryption complete\n");
            return decryptedJson;
            
        } catch (Exception e) {
            System.err.println("✗ Response decryption failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to decrypt response: " + e.getMessage(), e);
        }
    }
}