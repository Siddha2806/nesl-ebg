package com.msedcl.nesl.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Encrypted response from NeSL
 */
public class NeslEncryptedResponse {
    
    @JsonProperty("sessionId")
    private String sessionId; // RSA encrypted session key
    
    @JsonProperty("ciphertext")
    private String ciphertext; // AES encrypted response
    
    @JsonProperty("digisign")
    private String digisign; // Digital signature
    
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