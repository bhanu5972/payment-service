package com.example.payment.controller;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.dto.RefundRequest;
import com.example.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/payments")
@Tag(name = "Payment Management", description = "Endpoints for processing payments and refunds")
public class PaymentController {
    
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);
    
    private final PaymentService paymentService;
    
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
    
    @PostMapping("/charge")
    @Operation(summary = "Charge payment", description = "Process a payment for an order")
    public ResponseEntity<PaymentResponse> charge(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentRequest request) {
        log.info("POST /v1/payments/charge - orderId: {}, idempotencyKey: {}", 
                 request.getOrderId(), idempotencyKey);
        PaymentResponse response = paymentService.charge(idempotencyKey, request);
        HttpStatus status = response.getSuccess() ? HttpStatus.OK : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(response);
    }
    
    @PostMapping("/refund")
    @Operation(summary = "Refund payment", description = "Process a refund for a payment")
    public ResponseEntity<PaymentResponse> refund(@Valid @RequestBody RefundRequest request) {
        log.info("POST /v1/payments/refund - paymentId: {}", request.getPaymentId());
        PaymentResponse response = paymentService.refund(request);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment by order ID", description = "Retrieve payment details for an order")
    public ResponseEntity<?> getPaymentByOrderId(@PathVariable UUID orderId) {
        log.info("GET /v1/payments/order/{}", orderId);
        var payment = paymentService.getPaymentByOrderId(orderId);
        if (payment == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(payment);
    }
    
    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment by ID", description = "Retrieve payment details by payment ID")
    public ResponseEntity<?> getPayment(@PathVariable UUID paymentId) {
        log.info("GET /v1/payments/{}", paymentId);
        var payment = paymentService.getPayment(paymentId);
        if (payment == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(payment);
    }
}