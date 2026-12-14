package com.ittracker.dto.settings;

import java.math.BigDecimal;

public record CurrencyRequest(
    BigDecimal rate
) {}