package com.ittracker.dto.settings;

import java.util.List;

public record SettingListRequest(
    List<String> items
) {}