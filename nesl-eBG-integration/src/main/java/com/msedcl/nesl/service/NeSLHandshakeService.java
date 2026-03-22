package com.msedcl.nesl.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.msedcl.nesl.model.request.BGDocumentPullRequest;
import com.msedcl.nesl.model.request.NeslEncryptedRequest;
import com.msedcl.nesl.model.response.NeslEncryptedResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * NeSL API Integration Service with Encryption
 * 
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
@Service
public class NeSLHandshakeService {

    @Autowired
    @Qualifier("neslRestTemplate")
    private RestTemplate restTemplate;

    @Autowired
    private NeslEncryptionService encryptionService;

    @Value("${nesl.api.base-url}")
    private String baseUrl;

    @Value("${nesl.api.username}")
    private String username;

    @Value("${nesl.api.password}")
    private String password;

    private ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Helper to repeat string (Java 8 compatible)
     */
    private String repeat(String str, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(str);
        }
        return sb.toString();
    }

    /**
     * Test basic SSL/TLS handshake (without encryption)
     */
    public String testSSLHandshake() {
        
        String endpoint = baseUrl + "/request";
        
        System.out.println("=== Testing Basic SSL/TLS Handshake ===");
        System.out.println("Endpoint: " + endpoint);
        System.out.println("Username: " + username);
        
        try {
            HttpHeaders headers = createHeaders();
            
            // Simple test payload (unencrypted)
            String testPayload = "{"
                    + "\"txn_id\":\"TEST001\","
                    + "\"ebg_ref_no\":\"TEST123\","
                    + "\"retrieval_type\":\"lastrecord\","
                    + "\"dde_sbmtr_txnid\":\"\""
                    + "}";
            
            HttpEntity<String> entity = new HttpEntity<>(testPayload, headers);
            
            System.out.println("→ Sending unencrypted test request...");
            
            ResponseEntity<String> response = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    entity,
                    String.class
            );
            
            System.out.println("✓ SSL HANDSHAKE SUCCESSFUL!");
            System.out.println("Status Code: " + response.getStatusCode());
            System.out.println("Response: " + response.getBody());
            
            return "SUCCESS: " + response.getStatusCode() + "\n" + response.getBody();
            
        } catch (HttpClientErrorException e) {
            System.out.println("✗ HTTP Client Error: " + e.getStatusCode());
            System.out.println("Response: " + e.getResponseBodyAsString());
            return "HTTP ERROR " + e.getStatusCode() + ": " + e.getResponseBodyAsString();
            
        } catch (Exception e) {
            System.out.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
            return "ERROR: " + e.getMessage();
        }
    }

    /**
     * Test encrypted request/response flow
     */
    public String testEncryptedRequest(String txnId, String ebgRefNo, String retrievalType) {
        
        String endpoint = baseUrl + "/request";
        
        System.out.println(repeat("=", 80));
        System.out.println("=== Testing Encrypted Request/Response ===");
        System.out.println("Endpoint: " + endpoint);
        System.out.println("Transaction ID: " + txnId);
        System.out.println("eBG Reference: " + ebgRefNo);
        System.out.println("Retrieval Type: " + retrievalType);
        System.out.println(repeat("=", 80));
        
        StringBuilder result = new StringBuilder();
        result.append("=== NeSL ENCRYPTED API TEST ===\n\n");
        
        // Check if encryption keys are loaded
        if (!encryptionService.areKeysLoaded()) {
            String error = "ERROR: Encryption keys not loaded!\n" +
                    "Please configure:\n" +
                    "- nesl.encryption.nesl-public-cert-path\n" +
                    "- nesl.encryption.msedcl-pfx-path";
            System.out.println("✗ " + error);
            result.append(error);
            return result.toString();
        }
        
        try {
            HttpHeaders headers = createHeaders();
            
            // STEP 1: Create plain request
            System.out.println("\n--- STEP 1: Plain Request (Before Encryption) ---");
            BGDocumentPullRequest plainRequest = new BGDocumentPullRequest(
                    txnId, 
                    ebgRefNo, 
                    retrievalType
            );
            
            String plainJson = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(plainRequest);
            System.out.println(plainJson);
            
            result.append("1. PLAIN REQUEST (Before Encryption):\n");
            result.append(plainJson).append("\n\n");
            result.append(repeat("-", 80)).append("\n\n");
            
            // STEP 2: Encrypt the request
            System.out.println("\n--- STEP 2: Encrypting Request ---");
            NeslEncryptedRequest encryptedRequest = encryptionService.encryptRequest(plainRequest);
            
            String encryptedJson = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(encryptedRequest);
            System.out.println(encryptedJson);
            
            result.append("2. ENCRYPTED REQUEST (Sent to NeSL):\n");
            result.append(encryptedJson).append("\n\n");
            result.append("Details:\n");
            result.append("- sessionId length: ").append(encryptedRequest.getSessionId().length()).append(" chars\n");
            result.append("- ciphertext length: ").append(encryptedRequest.getCiphertext().length()).append(" chars\n");
            result.append("- digisign length: ").append(encryptedRequest.getDigisign().length()).append(" chars\n\n");
            result.append(repeat("-", 80)).append("\n\n");
            
            HttpEntity<String> entity = new HttpEntity<>(encryptedJson, headers);
            
            // STEP 3: Send request
            System.out.println("\n--- STEP 3: Sending to NeSL ---");
            System.out.println("→ POST " + endpoint);
            
            ResponseEntity<String> response = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    entity,
                    String.class
            );
            
            System.out.println("✓ Response received!");
            System.out.println("Status Code: " + response.getStatusCode());
            
            String rawResponse = response.getBody();
            System.out.println("\n--- STEP 4: Raw Response from NeSL ---");
            System.out.println(rawResponse);
            
            result.append("3. RAW ENCRYPTED RESPONSE from NeSL:\n");
            result.append("Status Code: ").append(response.getStatusCode()).append("\n");
            result.append(rawResponse).append("\n\n");
            result.append(repeat("-", 80)).append("\n\n");
            
            // STEP 4: Try to decrypt response
            try {
                System.out.println("\n--- STEP 5: Decrypting Response ---");
                
                NeslEncryptedResponse encryptedResponse = objectMapper.readValue(
                        rawResponse, 
                        NeslEncryptedResponse.class
                );
                
                String decryptedResponse = encryptionService.decryptResponse(encryptedResponse);
                
                // Pretty print decrypted JSON
                Object jsonObject = objectMapper.readValue(decryptedResponse, Object.class);
                String prettyDecrypted = objectMapper.writerWithDefaultPrettyPrinter()
                        .writeValueAsString(jsonObject);
                
                System.out.println(prettyDecrypted);
                
                result.append("4. DECRYPTED RESPONSE (Plain JSON):\n");
                result.append(prettyDecrypted).append("\n\n");
                result.append(repeat("-", 80)).append("\n\n");
                result.append("✓ SUCCESS! Full encrypted flow completed successfully!\n");
                
                System.out.println("\n" + repeat("=", 80));
                System.out.println("✓ ENCRYPTED FLOW SUCCESSFUL!");
                System.out.println(repeat("=", 80));
                
            } catch (Exception decryptError) {
                System.out.println("\n⚠ Could not decrypt response");
                System.out.println("Error: " + decryptError.getMessage());
                decryptError.printStackTrace();
                
                result.append("⚠ WARNING: Could not decrypt response\n");
                result.append("This might be an error response from NeSL\n");
                result.append("Error: ").append(decryptError.getMessage()).append("\n");
            }
            
            return result.toString();
            
        } catch (HttpClientErrorException e) {
            String error = "\n✗ HTTP Client Error: " + e.getStatusCode() + "\n" +
                    "Response: " + e.getResponseBodyAsString();
            System.out.println(error);
            result.append(error);
            return result.toString();
            
        } catch (HttpServerErrorException e) {
            String error = "\n✗ HTTP Server Error: " + e.getStatusCode() + "\n" +
                    "Response: " + e.getResponseBodyAsString();
            System.out.println(error);
            result.append(error);
            return result.toString();
            
        } catch (ResourceAccessException e) {
            String error = "\n✗ Connection Error: " + e.getMessage();
            System.out.println(error);
            e.printStackTrace();
            result.append(error);
            return result.toString();
            
        } catch (Exception e) {
            String error = "\n✗ Unexpected Error: " + e.getMessage();
            System.out.println(error);
            e.printStackTrace();
            result.append(error);
            return result.toString();
        }
    }

    /**
     * Create HTTP headers with Basic Authentication
     */
    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        // Basic Authentication
        String auth = username + ":" + password;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        String authHeader = "Basic " + new String(encodedAuth);
        headers.set("Authorization", authHeader);
        
        return headers;
    }
}