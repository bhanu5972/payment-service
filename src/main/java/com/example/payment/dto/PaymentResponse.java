package com.example.payment.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class PaymentResponse {
    private UUID paymentId;
    private UUID orderId;
    private Boolean success;
    private String status;
    private String message;
    private String reference;
    private LocalDateTime createdAt;
    
    // Default constructor
    public PaymentResponse() {}
    
    // Constructor for success
    public PaymentResponse(UUID paymentId, UUID orderId, Boolean success, 
                           String status, String reference, LocalDateTime createdAt) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.success = success;
        this.status = status;
        this.reference = reference;
        this.createdAt = createdAt;
    }
    
    // Constructor for failure
    public PaymentResponse(UUID orderId, Boolean success, String status, String message) {
        this.orderId = orderId;
        this.success = success;
        this.status = status;
        this.message = message;
    }
    
    // Getters and Setters
    public UUID getPaymentId() { return paymentId; }
    public void setPaymentId(UUID paymentId) { this.paymentId = paymentId; }
    
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}