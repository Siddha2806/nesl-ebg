package com.msedcl.nesl.controller;

import com.msedcl.nesl.service.NeSLHandshakeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * NeSL SSL Handshake and Encrypted API Test Controller
 *
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
@RestController
@RequestMapping("/api/nesl/test")
public class NeSLHandshakeController {

    @Autowired
    private NeSLHandshakeService handshakeService;

    /**
     * Test basic SSL/TLS handshake (without encryption)
     *
     * GET http://localhost:8080/api/nesl/test/handshake
     */
    @GetMapping("/handshake")
    public ResponseEntity<String> testHandshake() {
        System.out.println("→ Basic handshake test endpoint called");

        try {
            String result = handshakeService.testSSLHandshake();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.out.println("✗ Test failed: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body("Test failed: " + e.getMessage());
        }
    }

    /**
     * Test encrypted request/response flow
     *
     * GET http://localhost:8080/api/nesl/test/encrypted?txnId=TEST001&ebgRefNo=EBG123&retrievalType=lastrecord
     */
    /**
     * Test encrypted request/response flow
     *
     * GET http://localhost:8080/api/nesl/test/encrypted?txnId=MSEDCL001&ebgRefNo=EBG123&retrievalType=Issuance
     */
    @GetMapping(value = "/encrypted", produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> testEncrypted(
            @RequestParam(defaultValue = "MSEDCL001") String txnId,
            @RequestParam(defaultValue = "EBG123") String ebgRefNo,
            @RequestParam(defaultValue = "Issuance") String retrievalType) {
        
        System.out.println("→ Encrypted test endpoint called");
        System.out.println("Parameters: txnId=" + txnId + ", ebgRefNo=" + ebgRefNo + ", retrievalType=" + retrievalType);

        try {
            String result = handshakeService.testEncryptedRequest(txnId, ebgRefNo, retrievalType);
            
            // Wrap in HTML with <pre> tag for proper formatting
            String htmlResponse = "<!DOCTYPE html>" +
                    "<html>" +
                    "<head>" +
                    "<meta charset='UTF-8'>" +
                    "<title>NeSL Encrypted API Test</title>" +
                    "<style>" +
                    "body { font-family: 'Courier New', monospace; margin: 20px; }" +
                    "pre { white-space: pre-wrap; word-wrap: break-word; font-size: 14px; line-height: 1.5; }" +
                    "</style>" +
                    "</head>" +
                    "<body>" +
                    "<pre>" + escapeHtml(result) + "</pre>" +
                    "</body>" +
                    "</html>";
            
            return ResponseEntity.ok(htmlResponse);
            
        } catch (Exception e) {
            System.out.println("✗ Test failed: " + e.getMessage());
            e.printStackTrace();
            
            String errorHtml = "<!DOCTYPE html>" +
                    "<html><body><pre style='color: red;'>" +
                    "Test failed: " + escapeHtml(e.getMessage()) +
                    "</pre></body></html>";
            
            return ResponseEntity.internalServerError().body(errorHtml);
        }
    }

    /**
     * Escape HTML characters
     */
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }

}