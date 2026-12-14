package com.ittracker.dto.settings;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record SettingsResponse(
    Map<String, List<String>> lists,
    List<CurrencyResponse> currencies,
    String rptCur,
    String defCur
) {
    public record CurrencyResponse(
        String code,
        BigDecimal rate
    ) {}
}