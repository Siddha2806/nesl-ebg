package com.msedcl.nesl.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.msedcl.nesl.model.request.BGDocumentPullRequest;
import com.msedcl.nesl.model.request.NeslEncryptedRequest;
import com.msedcl.nesl.model.response.NeslEncryptedResponse;
import com.msedcl.nesl.service.NeslEncryptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * REST API Controller for eTender Integration
 * 
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
@RestController
@RequestMapping("/api/nesl")
@CrossOrigin(origins = "*") // Allow CORS for eTender
public class NeslApiController {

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
     * Verify eBG Document - Called by eTender
     * 
     * POST /api/nesl/verify-ebg
     * 
     * Request:
     * {
     *   "txnId": "MSEDCL001",
     *   "ebgRefNo": "EBG123",
     *   "retrievalType": "Issuance"
     * }
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "eBG verified successfully",
     *   "data": { ... NeSL response ... }
     * }
     */
    @PostMapping("/verify-ebg")
    public ResponseEntity<Map<String, Object>> verifyEBG(@RequestBody Map<String, String> request) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            System.out.println("=== API Call from eTender ===");
            System.out.println("Request: " + request);
            
            // Validate encryption keys
            if (!encryptionService.areKeysLoaded()) {
                response.put("success", false);
                response.put("message", "Encryption keys not configured");
                return ResponseEntity.status(500).body(response);
            }
            
            // Extract parameters
            String txnId = request.get("txnId");
            String ebgRefNo = request.get("ebgRefNo");
            String retrievalType = request.getOrDefault("retrievalType", "Issuance");
            
            // Validate required fields
            if (txnId == null || ebgRefNo == null) {
                response.put("success", false);
                response.put("message", "Missing required fields: txnId and ebgRefNo");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Create plain request
            BGDocumentPullRequest plainRequest = new BGDocumentPullRequest(
                    txnId, ebgRefNo, retrievalType
            );
            
            // Encrypt request
            System.out.println("→ Encrypting request...");
            NeslEncryptedRequest encryptedRequest = encryptionService.encryptRequest(plainRequest);
            String encryptedJson = objectMapper.writeValueAsString(encryptedRequest);
            
            // Send to NeSL
            HttpHeaders headers = createHeaders();
            HttpEntity<String> entity = new HttpEntity<>(encryptedJson, headers);
            
            String endpoint = baseUrl + "/request";
            System.out.println("→ Calling NeSL: " + endpoint);
            
            ResponseEntity<String> neslResponse = restTemplate.exchange(
                    endpoint, HttpMethod.POST, entity, String.class
            );
            
            System.out.println("✓ NeSL Response: " + neslResponse.getStatusCode());
            
            // Decrypt response
            System.out.println("→ Decrypting response...");
            NeslEncryptedResponse encryptedResponse = objectMapper.readValue(
                    neslResponse.getBody(), NeslEncryptedResponse.class
            );
            
            String decryptedResponse = encryptionService.decryptResponse(encryptedResponse);
            Object responseData = objectMapper.readValue(decryptedResponse, Object.class);
            
            // Success response
            response.put("success", true);
            response.put("message", "eBG verified successfully");
            response.put("statusCode", neslResponse.getStatusCode().value());
            response.put("data", responseData);
            
            System.out.println("✓ Response sent to eTender\n");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.out.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("message", "Error: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Verify eBG Document with Detailed Info - Shows encryption/decryption steps
     * 
     * POST /api/nesl/verify-ebg-detailed
     * 
     * Response includes:
     * - Plain request
     * - Encrypted request
     * - Encrypted response from NeSL
     * - Decrypted response
     */
    
    @PostMapping("/verify-ebg-detailed")
    public ResponseEntity<Map<String, Object>> verifyEBGDetailed(@RequestBody Map<String, String> request) {
        
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> details = new HashMap<>();
        
        try {
            System.out.println("=== Detailed API Call ===");
            System.out.println("Request: " + request);
            
            // Validate encryption keys
            if (!encryptionService.areKeysLoaded()) {
                response.put("success", false);
                response.put("message", "Encryption keys not configured");
                return ResponseEntity.status(500).body(response);
            }
            
            // Extract parameters
            String txnId = request.get("txnId");
            String ebgRefNo = request.get("ebgRefNo");
            String retrievalType = request.getOrDefault("retrievalType", "Issuance");
            
            // Validate required fields
            if (txnId == null || ebgRefNo == null) {
                response.put("success", false);
                response.put("message", "Missing required fields: txnId and ebgRefNo");
                return ResponseEntity.badRequest().body(response);
            }
            
            // STEP 1: Create plain request
            System.out.println("\n--- STEP 1: Plain Request ---");
            BGDocumentPullRequest plainRequest = new BGDocumentPullRequest(
                    txnId, ebgRefNo, retrievalType
            );
            String plainJson = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(plainRequest);
            System.out.println(plainJson);
            details.put("plainRequest", objectMapper.readValue(plainJson, Object.class));
            
            // STEP 2: Encrypt request
            System.out.println("\n--- STEP 2: Encrypting Request ---");
            NeslEncryptedRequest encryptedRequest = encryptionService.encryptRequest(plainRequest);
            String encryptedJson = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(encryptedRequest);
            System.out.println(encryptedJson);
            details.put("encryptedRequest", objectMapper.readValue(encryptedJson, Object.class));
            
            // STEP 3: Send to NeSL
            System.out.println("\n--- STEP 3: Sending to NeSL ---");
            HttpHeaders headers = createHeaders();
            HttpEntity<String> entity = new HttpEntity<>(
                    objectMapper.writeValueAsString(encryptedRequest), 
                    headers
            );
            
            String endpoint = baseUrl + "/request";
            System.out.println("→ POST " + endpoint);
            
            ResponseEntity<String> neslResponse = restTemplate.exchange(
                    endpoint, HttpMethod.POST, entity, String.class
            );
            
            System.out.println("✓ Response Status: " + neslResponse.getStatusCode());
            String rawEncryptedResponse = neslResponse.getBody();
            System.out.println("Raw Response:\n" + rawEncryptedResponse);
            
            // Pretty print encrypted response
            Object encryptedResponseObj = objectMapper.readValue(rawEncryptedResponse, Object.class);
            details.put("encryptedResponse", encryptedResponseObj);
            
            // STEP 4: Try to decrypt response
            System.out.println("\n--- STEP 4: Decrypting Response ---");
            try {
                NeslEncryptedResponse encryptedResponse = objectMapper.readValue(
                        rawEncryptedResponse, NeslEncryptedResponse.class
                );
                
                String decryptedResponse = encryptionService.decryptResponse(encryptedResponse);
                
                // Pretty print decrypted response
                Object decryptedResponseObj = objectMapper.readValue(decryptedResponse, Object.class);
                details.put("decryptedResponse", decryptedResponseObj);
                
                System.out.println("✓ Decryption successful");
                
                response.put("success", true);
                response.put("message", "eBG verified successfully");
                
            } catch (Exception decryptError) {
                System.out.println("✗ Decryption failed: " + decryptError.getMessage());
                decryptError.printStackTrace();
                
                // Still include the error in details
                details.put("decryptionError", decryptError.getMessage());
                details.put("decryptedResponse", "DECRYPTION FAILED: " + decryptError.getMessage());
                
                response.put("success", false);
                response.put("message", "Response received but decryption failed: " + decryptError.getMessage());
            }
            
            response.put("statusCode", neslResponse.getStatusCode().value());
            response.put("details", details);
            
            System.out.println("\n✓ Response prepared\n");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.out.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("message", "Error: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            
            // Include whatever details we collected so far
            if (!details.isEmpty()) {
                response.put("details", details);
            }
            
            return ResponseEntity.status(500).body(response);
        }
    }
    
    
    
    /**
     * Health Check - For monitoring
     * 
     * GET /api/nesl/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "NeSL Integration Microservice");
        response.put("version", "1.0.0");
        response.put("encryptionKeysLoaded", encryptionService.areKeysLoaded());
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }

    /**
     * Create HTTP headers with Basic Authentication
     */
    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        String auth = username + ":" + password;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        
        return headers;
    }
}