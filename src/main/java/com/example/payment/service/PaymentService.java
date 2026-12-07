package com.example.payment.service;

import com.example.payment.api.CreatePaymentRequest;
import com.example.payment.api.PaymentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class PaymentService {

    private final ConcurrentMap<UUID, PaymentResponse> payments = new ConcurrentHashMap<>();

    public PaymentResponse create(CreatePaymentRequest request) {
        PaymentResponse payment = new PaymentResponse(
                UUID.randomUUID(),
                request.amount(),
                request.currency(),
                "RECEIVED",
                Instant.now());
        payments.put(payment.id(), payment);
        return payment;
    }

    public PaymentResponse findById(UUID id) {
        PaymentResponse payment = payments.get(id);
        if (payment == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return payment;
    }
}
