package com.ittracker.controller;

import com.ittracker.dto.settings.*;
import com.ittracker.service.SettingsService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5501",
    "http://10.28.205.44:5501"
})
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public SettingsResponse getSettings() {
        return settingsService.getSettings();
    }

    @PutMapping("/lists/{listKey}")
    public List<String> updateList(
            @PathVariable String listKey,
            @RequestBody SettingListRequest request) {

        return settingsService.updateList(listKey, request);
    }

    @PostMapping("/currencies")
    @ResponseStatus(HttpStatus.CREATED)
    public SettingsResponse.CurrencyResponse createCurrency(
            @RequestBody CurrencyCreateRequest request) {

        return settingsService.createCurrency(request);
    }

    @PutMapping("/currencies/{code}")
    public SettingsResponse.CurrencyResponse updateCurrency(
            @PathVariable String code,
            @RequestBody CurrencyRequest request) {

        return settingsService.updateCurrency(code, request);
    }

    @DeleteMapping("/currencies/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCurrency(@PathVariable String code) {
        settingsService.deleteCurrency(code);
    }

    @PutMapping("/preferences")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePreferences(
            @RequestBody PreferencesRequest request) {

        settingsService.updatePreferences(request);
    }
}