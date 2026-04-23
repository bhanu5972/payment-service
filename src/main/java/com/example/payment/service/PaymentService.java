package com.example.payment.service;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.dto.RefundRequest;
import com.example.payment.entity.IdempotencyKey;
import com.example.payment.entity.Payment;
import com.example.payment.repository.IdempotencyKeyRepository;
import com.example.payment.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {
    
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    
    private final PaymentRepository paymentRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;
    
    // Metrics - REQUIRED by assignment
    private final Counter paymentsFailedCounter;
    private final Counter paymentsSuccessCounter;
    private final Counter refundsCounter;
    
    public PaymentService(PaymentRepository paymentRepository,
                          IdempotencyKeyRepository idempotencyKeyRepository,
                          ObjectMapper objectMapper,
                          MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.objectMapper = objectMapper;
        
        // Initialize metrics (payments_failed_total is required)
        this.paymentsFailedCounter = Counter.builder("payments_failed_total")
                .description("Total number of failed payments")
                .register(meterRegistry);
        
        this.paymentsSuccessCounter = Counter.builder("payments_success_total")
                .description("Total number of successful payments")
                .register(meterRegistry);
        
        this.refundsCounter = Counter.builder("refunds_processed_total")
                .description("Total number of refunds processed")
                .register(meterRegistry);
    }
    
    @Transactional
    public PaymentResponse charge(String idempotencyKey, PaymentRequest request) {
        log.info("Processing payment for order: {}, idempotencyKey: {}", 
                 request.getOrderId(), idempotencyKey);
        
        // Check idempotency
        IdempotencyKey existingKey = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existingKey != null) {
            log.info("Returning cached response for idempotency key: {}", idempotencyKey);
            try {
                return objectMapper.readValue(existingKey.getResponse(), PaymentResponse.class);
            } catch (Exception e) {
                log.error("Failed to deserialize cached response", e);
            }
        }
        
        // Check if payment already exists for this order
        if (paymentRepository.findByOrderId(request.getOrderId()).isPresent()) {
            Payment existingPayment = paymentRepository.findByOrderId(request.getOrderId()).get();
            log.info("Payment already exists for order: {}", request.getOrderId());
            
            PaymentResponse response = new PaymentResponse(
                existingPayment.getPaymentId(),
                existingPayment.getOrderId(),
                "SUCCESS".equals(existingPayment.getStatus()),
                existingPayment.getStatus(),
                existingPayment.getReference(),
                existingPayment.getCreatedAt()
            );
            
            // Cache response
            cacheIdempotencyResponse(idempotencyKey, response);
            return response;
        }
        
        // Simulate payment processing
        PaymentResponse response;
        
        // For testing: simulate failure if requested
        if (request.isSimulateFailure()) {
            log.warn("Simulating payment failure for order: {}", request.getOrderId());
            
            Payment failedPayment = new Payment();
            failedPayment.setOrderId(request.getOrderId());
            failedPayment.setAmount(request.getAmount());
            failedPayment.setMethod(request.getMethod());
            failedPayment.setStatus("FAILED");
            failedPayment.setFailureReason("Simulated payment failure");
            paymentRepository.save(failedPayment);
            
            paymentsFailedCounter.increment();  // ← REQUIRED METRIC
            
            response = new PaymentResponse(
                request.getOrderId(),
                false,
                "FAILED",
                "Payment simulation failed"
            );
        } else {
            // Successful payment
            String reference = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            
            Payment payment = new Payment();
            payment.setOrderId(request.getOrderId());
            payment.setAmount(request.getAmount());
            payment.setMethod(request.getMethod());
            payment.setStatus("SUCCESS");
            payment.setReference(reference);
            payment = paymentRepository.save(payment);
            
            paymentsSuccessCounter.increment();
            
            response = new PaymentResponse(
                payment.getPaymentId(),
                payment.getOrderId(),
                true,
                "SUCCESS",
                reference,
                payment.getCreatedAt()
            );
            
            log.info("Payment successful for order: {}, reference: {}", request.getOrderId(), reference);
        }
        
        // Cache response for idempotency
        cacheIdempotencyResponse(idempotencyKey, response);
        
        return response;
    }
    
    @Transactional
    public PaymentResponse refund(RefundRequest request) {
        log.info("Processing refund for payment: {}", request.getPaymentId());
        
        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new RuntimeException("Payment not found: " + request.getPaymentId()));
        
        if (!"SUCCESS".equals(payment.getStatus())) {
            throw new RuntimeException("Cannot refund payment with status: " + payment.getStatus());
        }
        
        // Update payment status to REFUNDED
        payment.setStatus("REFUNDED");
        paymentRepository.save(payment);
        
        refundsCounter.increment();
        
        log.info("Refund processed for payment: {}, order: {}", request.getPaymentId(), payment.getOrderId());
        
        PaymentResponse response = new PaymentResponse(
            payment.getPaymentId(),
            payment.getOrderId(),
            true,
            "REFUNDED",
            payment.getReference(),
            LocalDateTime.now()
        );
        
        return response;
    }
    
    private void cacheIdempotencyResponse(String idempotencyKey, PaymentResponse response) {
        try {
            String responseJson = objectMapper.writeValueAsString(response);
            IdempotencyKey key = new IdempotencyKey(idempotencyKey, responseJson);
            idempotencyKeyRepository.save(key);
        } catch (Exception e) {
            log.error("Failed to cache idempotency response", e);
        }
    }
    
    @Transactional(readOnly = true)
    public Payment getPaymentByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId).orElse(null);
    }
    
    @Transactional(readOnly = true)
    public Payment getPayment(UUID paymentId) {
        return paymentRepository.findById(paymentId).orElse(null);
    }
    
    // Getter methods for metrics (for debugging)
    public double getPaymentsFailedCount() {
        return paymentsFailedCounter.count();
    }
    
    public double getPaymentsSuccessCount() {
        return paymentsSuccessCounter.count();
    }
}