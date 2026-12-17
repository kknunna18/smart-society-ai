package com.example.smartsocietyai.payment.exception;

public class PaymentConfirmationExpiredException extends RuntimeException {
    public PaymentConfirmationExpiredException(String message) {
        super(message);
    }
}
