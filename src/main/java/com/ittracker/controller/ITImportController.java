
package com.ittracker.controller;

import com.ittracker.dto.ITBulkImportRequest;
import com.ittracker.service.ITImportService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/import")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5501",
    "http://10.28.205.44:5501"
})
public class ITImportController {

    private final ITImportService importService;

    public ITImportController(ITImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> importBulk(
            @RequestBody ITBulkImportRequest request) {

        Map<String, Object> result =
                importService.importBulk(request);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(result);
    }
}
