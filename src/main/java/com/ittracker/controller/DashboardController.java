
package com.ittracker.controller;

import com.ittracker.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5501",
    "http://10.28.205.44:5501"
})
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public Map<String, Object> getDashboard(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String factory,
            @RequestParam(required = false, name = "type") String type,
            @RequestParam(required = false) String pic,
            @RequestParam(required = false) String pay) {

        return dashboardService.getDashboard(
                year, month, factory, type, pic, pay);
    }
}
