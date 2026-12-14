package com.ittracker.service;

import com.ittracker.dto.settings.*;
import com.ittracker.entity.AppSetting;
import com.ittracker.entity.SettingItem;
import com.ittracker.entity.Currency;
import com.ittracker.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
public class SettingsService {

    private final SettingItemRepository itemRepository;
    private final CurrencyRepository currencyRepository;
    private final AppSettingRepository appSettingRepository;

    private static final List<String> ALLOWED_LISTS = List.of(
        "factory",
        "dept",
        "pic",
        "catproc",
        "catproj",
        "vendor",
        "paydesc",
        "year"
    );

    public SettingsService(
            SettingItemRepository itemRepository,
            CurrencyRepository currencyRepository,
            AppSettingRepository appSettingRepository) {

        this.itemRepository = itemRepository;
        this.currencyRepository = currencyRepository;
        this.appSettingRepository = appSettingRepository;
    }

    @Transactional(readOnly = true)
    public SettingsResponse getSettings() {

        Map<String, List<String>> lists = new LinkedHashMap<>();

        for (String key : ALLOWED_LISTS) {
            lists.put(
                key,
                itemRepository
                    .findByListKeyOrderBySortOrderAsc(key)
                    .stream()
                    .map(SettingItem::getItemValue)
                    .toList()
            );
        }

        List<SettingsResponse.CurrencyResponse> currencies =
            currencyRepository.findAllByOrderByCurrencyCodeAsc()
                .stream()
                .map(c -> new SettingsResponse.CurrencyResponse(
                    c.getCurrencyCode(),
                    c.getExchangeRate()
                ))
                .toList();

        return new SettingsResponse(
            lists,
            currencies,
            getPreference("RPT_CUR", "TWD"),
            getPreference("DEF_CUR", "IDR")
        );
    }

    
    
    @Transactional
    public List<String> updateList(
            String listKey,
            SettingListRequest request) {
    
        validateListKey(listKey);
    
        if (request.items() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Daftar item tidak boleh null."
            );
        }
    
        // Hilangkan item kosong dan duplikasi,
        // sekaligus mempertahankan urutan.
        LinkedHashSet<String> uniqueItems = new LinkedHashSet<>();
    
        for (String item : request.items()) {
            if (item == null || item.isBlank()) {
                continue;
            }
    
            uniqueItems.add(item.trim());
        }
    
        // 1. Hapus data lama berdasarkan LIST_KEY.
        itemRepository.deleteByListKey(listKey);
    
        // 2. Pastikan DELETE dieksekusi ke Oracle
        //    sebelum INSERT data baru.
        itemRepository.flush();
    
        // 3. Siapkan data baru.
        List<SettingItem> items = new ArrayList<>();
    
        int order = 0;
    
        for (String value : uniqueItems) {
            SettingItem item = new SettingItem();
    
            item.setListKey(listKey);
            item.setItemValue(value);
            item.setSortOrder(order++);
    
            items.add(item);
        }
    
        // 4. Simpan daftar baru.
        itemRepository.saveAll(items);
    
        // 5. Pastikan INSERT berhasil sebelum method selesai.
        itemRepository.flush();
    
        return items.stream()
            .map(SettingItem::getItemValue)
            .toList();
    }


    @Transactional
    public SettingsResponse.CurrencyResponse createCurrency(
            CurrencyCreateRequest request) {

        String code = validateCurrencyCode(request.code());
        validateRate(request.rate());

        if (currencyRepository.existsById(code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Currency sudah tersedia: " + code
            );
        }

        Currency currency = new Currency();
        currency.setCurrencyCode(code);
        currency.setExchangeRate(request.rate());

        Currency saved = currencyRepository.save(currency);

        return new SettingsResponse.CurrencyResponse(
            saved.getCurrencyCode(),
            saved.getExchangeRate()
        );
    }

    @Transactional
    public SettingsResponse.CurrencyResponse updateCurrency(
            String code,
            CurrencyRequest request) {

        String currencyCode = validateCurrencyCode(code);
        validateRate(request.rate());

        Currency currency = currencyRepository.findById(currencyCode)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Currency tidak ditemukan: " + currencyCode
            ));

        currency.setExchangeRate(request.rate());

        Currency saved = currencyRepository.save(currency);

        return new SettingsResponse.CurrencyResponse(
            saved.getCurrencyCode(),
            saved.getExchangeRate()
        );
    }

    @Transactional
    public void deleteCurrency(String code) {

        String currencyCode = validateCurrencyCode(code);

        if (!currencyRepository.existsById(currencyCode)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Currency tidak ditemukan."
            );
        }

        String defaultCurrency = getPreference("DEF_CUR", "IDR");
        String reportingCurrency = getPreference("RPT_CUR", "TWD");

        if (currencyCode.equals(defaultCurrency)
                || currencyCode.equals(reportingCurrency)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Currency sedang digunakan sebagai mata uang default atau laporan."
            );
        }

        currencyRepository.deleteById(currencyCode);
    }

    @Transactional
    public void updatePreferences(PreferencesRequest request) {

        String rptCur = validateCurrencyCode(request.rptCur());
        String defCur = validateCurrencyCode(request.defCur());

        if (!currencyRepository.existsById(rptCur)
                || !currencyRepository.existsById(defCur)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Mata uang yang dipilih belum terdaftar."
            );
        }

        savePreference("RPT_CUR", rptCur);
        savePreference("DEF_CUR", defCur);
    }

    private String getPreference(String key, String defaultValue) {

        return appSettingRepository.findById(key)
            .map(AppSetting::getSettingValue)
            .orElse(defaultValue);
    }

    private void savePreference(String key, String value) {

        AppSetting setting = appSettingRepository.findById(key)
            .orElseGet(() -> {
                AppSetting s = new AppSetting();
                s.setSettingKey(key);
                return s;
            });

        setting.setSettingValue(value);
        appSettingRepository.save(setting);
    }

    private void validateListKey(String key) {

        if (key == null || !ALLOWED_LISTS.contains(key)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Jenis daftar Settings tidak dikenal."
            );
        }
    }

    private String validateCurrencyCode(String code) {

        if (code == null || !code.trim().matches("[A-Za-z]{3,10}")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Kode currency harus terdiri dari 3-10 huruf."
            );
        }

        return code.trim().toUpperCase();
    }

    private void validateRate(BigDecimal rate) {

        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Exchange rate harus lebih besar dari nol."
            );
        }
    }
}