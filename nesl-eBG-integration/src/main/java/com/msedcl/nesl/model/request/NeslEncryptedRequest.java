package com.msedcl.nesl.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Encrypted request format as per NeSL API specification
 */
public class NeslEncryptedRequest {
    
    @JsonProperty("sessionId")
    private String sessionId; // RSA encrypted session key
    
    @JsonProperty("ciphertext")
    private String ciphertext; // AES encrypted payload
    
    @JsonProperty("digisign")
    private String digisign; // Digital signature of unencrypted payload
    
    public NeslEncryptedRequest() {}
    
    public NeslEncryptedRequest(String sessionId, String ciphertext, String digisign) {
        this.sessionId = sessionId;
        this.ciphertext = ciphertext;
        this.digisign = digisign;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getCiphertext() {
        return ciphertext;
    }

    public void setCiphertext(String ciphertext) {
        this.ciphertext = ciphertext;
    }

    public String getDigisign() {
        return digisign;
    }

    public void setDigisign(String digisign) {
        this.digisign = digisign;
    }
}