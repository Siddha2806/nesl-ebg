package com.msedcl.nesl.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Plain BG Document Pull request (before encryption)
 */
public class BGDocumentPullRequest {
    
    @JsonProperty("txn_id")
    private String txnId;
    
    @JsonProperty("ebg_ref_no")
    private String ebgRefNo;
    
    @JsonProperty("retrieval_type")
    private String retrievalType; // Issuance, Amendment, Renewal, etc.
    
    @JsonProperty("dde_sbmtr_txnid")
    private String ddeSbmtrTxnid;
    
    public BGDocumentPullRequest() {}
    
    public BGDocumentPullRequest(String txnId, String ebgRefNo, String retrievalType) {
        this.txnId = txnId;
        this.ebgRefNo = ebgRefNo;
        this.retrievalType = retrievalType;
        this.ddeSbmtrTxnid = "";
    }

    public String getTxnId() {
        return txnId;
    }

    public void setTxnId(String txnId) {
        this.txnId = txnId;
    }

    public String getEbgRefNo() {
        return ebgRefNo;
    }

    public void setEbgRefNo(String ebgRefNo) {
        this.ebgRefNo = ebgRefNo;
    }

    public String getRetrievalType() {
        return retrievalType;
    }

    public void setRetrievalType(String retrievalType) {
        this.retrievalType = retrievalType;
    }

    public String getDdeSbmtrTxnid() {
        return ddeSbmtrTxnid;
    }

    public void setDdeSbmtrTxnid(String ddeSbmtrTxnid) {
        this.ddeSbmtrTxnid = ddeSbmtrTxnid;
    }
}