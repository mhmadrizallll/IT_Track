package com.ittracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ITPaymentCreateRequest(
    Long reqno,
    String pdesc,
    String invno,
    LocalDate invdate,
    BigDecimal amount,
    LocalDate expdate,
    String progress,
    LocalDate actdate,
    String remarks
) {}