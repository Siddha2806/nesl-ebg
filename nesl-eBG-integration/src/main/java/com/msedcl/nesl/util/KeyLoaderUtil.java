package com.msedcl.nesl.util;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Enumeration;

/**
 * Utility to load keys directly from certificate files
 * 
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
public class KeyLoaderUtil {

    /**
     * Load public key from .cer file
     */
    public static PublicKey loadPublicKeyFromCer(String cerFilePath) throws Exception {
        System.out.println("Loading public key from: " + cerFilePath);
        
        FileInputStream fis = new FileInputStream(cerFilePath);
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        Certificate cert = cf.generateCertificate(fis);
        fis.close();
        
        System.out.println("✓ Public key loaded from CER file");
        return cert.getPublicKey();
    }

    /**
     * Load private key from .pfx/.p12 file
     */
    public static PrivateKey loadPrivateKeyFromPfx(String pfxFilePath, String password) throws Exception {
        System.out.println("Loading private key from: " + pfxFilePath);
        
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        FileInputStream fis = new FileInputStream(pfxFilePath);
        keyStore.load(fis, password.toCharArray());
        fis.close();

        // Get the first alias (usually there's only one key in the PFX)
        Enumeration<String> aliases = keyStore.aliases();
        if (!aliases.hasMoreElements()) {
            throw new Exception("No keys found in PFX file");
        }
        
        String alias = aliases.nextElement();
        System.out.println("Using key alias: " + alias);
        
        PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, password.toCharArray());
        
        if (privateKey == null) {
            throw new Exception("Private key not found for alias: " + alias);
        }
        
        System.out.println("✓ Private key loaded from PFX file");
        return privateKey;
    }
    
    /**
     * Load public key from .pfx/.p12 file (extracts from certificate)
     */
    public static PublicKey loadPublicKeyFromPfx(String pfxFilePath, String password) throws Exception {
        System.out.println("Loading public key from PFX: " + pfxFilePath);
        
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        FileInputStream fis = new FileInputStream(pfxFilePath);
        keyStore.load(fis, password.toCharArray());
        fis.close();

        String alias = keyStore.aliases().nextElement();
        Certificate cert = keyStore.getCertificate(alias);
        
        System.out.println("✓ Public key loaded from PFX certificate");
        return cert.getPublicKey();
    }
}