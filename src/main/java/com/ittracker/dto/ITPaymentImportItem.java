
package com.ittracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ITPaymentImportItem(
    Long paymentId,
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
