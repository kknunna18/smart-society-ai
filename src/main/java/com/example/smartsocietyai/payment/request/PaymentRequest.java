package com.example.smartsocietyai.payment.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(

        @NotNull
        Long apartmentId,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal amount,

        @NotBlank
        String description,

        @NotNull
        LocalDate dueDate

) {}
