package com.msedcl.nesl.config;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * RestTemplate Configuration with mTLS Support for NeSL API
 * 
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
@Configuration
public class NeslEbgConfiguration {

    @Value("${nesl.ebg.client.cert.path}")
    private String clientPrivateCertPath;

    @Value("${nesl.ebg.client.cert.password}")
    private String clientCertPassword;

    @Value("${nesl.api.timeout:30000}")
    private int timeout;

    @Bean(name = "neslRestTemplate")
    public RestTemplate neslRestTemplate() throws Exception {
        
        System.out.println("=== Initializing NeSL RestTemplate ===");
        System.out.println("Client Certificate Path: " + clientPrivateCertPath);
        
        // Check if certificate file exists
        File certFile = new File(clientPrivateCertPath);
        if (!certFile.exists()) {
            System.out.println("⚠ WARNING: Certificate file not found!");
            System.out.println("⚠ Creating basic RestTemplate without mTLS");
            System.out.println("⚠ SSL handshake may fail with NeSL");
            
            // Create basic RestTemplate without SSL
            HttpComponentsClientHttpRequestFactory factory = 
                    new HttpComponentsClientHttpRequestFactory();
            factory.setConnectTimeout(timeout);
            factory.setReadTimeout(timeout);
            
            return new RestTemplate(factory);
        }
        
        System.out.println("✓ Certificate file found, configuring mTLS...");
        
        try {
            // Load client certificate (.pfx)
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (FileInputStream fis = new FileInputStream(clientPrivateCertPath)) {
                keyStore.load(fis, clientCertPassword.toCharArray());
            }
            System.out.println("✓ Client certificate loaded successfully");
            
            // KeyManagerFactory
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(keyStore, clientCertPassword.toCharArray());
            System.out.println("✓ KeyManagerFactory initialized");
            
            // TrustManagerFactory
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init((KeyStore) null);
            System.out.println("✓ TrustManagerFactory initialized");
            
            // SSLContext
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(kmf.getKeyManagers(), tmf.getTrustManagers(), new SecureRandom());
            System.out.println("✓ SSLContext initialized with TLS");
            
            // SSLConnectionSocketFactory
            SSLConnectionSocketFactory sslSocketFactory = new SSLConnectionSocketFactory(
                    sslContext,
                    //new String[]{"TLSv1.2", "TLSv1.3"},
                    new String[]{"TLSv1.2"},
                    null,
                    NoopHostnameVerifier.INSTANCE
            );
            System.out.println("✓ SSL Socket Factory created");
            
            // HttpClient
            CloseableHttpClient httpClient = HttpClients.custom()
                    .setSSLSocketFactory(sslSocketFactory)
                    .build();
            System.out.println("✓ HTTP Client created with SSL support");
            
            // RestTemplate
            HttpComponentsClientHttpRequestFactory factory = 
                    new HttpComponentsClientHttpRequestFactory(httpClient);
            factory.setConnectTimeout(timeout);
            factory.setReadTimeout(timeout);
            
            System.out.println("✓ NeSL RestTemplate configured successfully with mTLS");
            System.out.println("   - Connect Timeout: " + timeout + "ms");
            System.out.println("   - Read Timeout: " + timeout + "ms");
            
            return new RestTemplate(factory);
            
        } catch (Exception e) {
            System.out.println("✗ Failed to configure NeSL RestTemplate with mTLS");
            e.printStackTrace();
            
            System.out.println("⚠ Falling back to basic RestTemplate");
            HttpComponentsClientHttpRequestFactory factory = 
                    new HttpComponentsClientHttpRequestFactory();
            factory.setConnectTimeout(timeout);
            factory.setReadTimeout(timeout);
            
            return new RestTemplate(factory);
        }
    }
}