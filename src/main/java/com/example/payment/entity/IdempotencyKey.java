package com.example.payment.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "key_id")
    private UUID keyId;
    
    @Column(name = "idempotency_key", unique = true, nullable = false, length = 255)
    private String idempotencyKey;
    
    @Column(columnDefinition = "TEXT")
    private String response;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    // Default constructor
    public IdempotencyKey() {}
    
    // Constructor with fields
    public IdempotencyKey(String idempotencyKey, String response) {
        this.idempotencyKey = idempotencyKey;
        this.response = response;
    }
    
    // Getters and Setters
    public UUID getKeyId() { return keyId; }
    public void setKeyId(UUID keyId) { this.keyId = keyId; }
    
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}