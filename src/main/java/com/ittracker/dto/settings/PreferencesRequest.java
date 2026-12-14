package com.ittracker.dto.settings;

public record PreferencesRequest(
    String rptCur,
    String defCur
) {}