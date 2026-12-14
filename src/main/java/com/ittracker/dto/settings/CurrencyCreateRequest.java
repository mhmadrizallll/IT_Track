package com.ittracker.dto.settings;

import java.math.BigDecimal;

public record CurrencyCreateRequest(
    String code,
    BigDecimal rate
) {}