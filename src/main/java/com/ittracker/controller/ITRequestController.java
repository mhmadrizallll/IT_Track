package com.ittracker.controller;

import com.ittracker.dto.ITRequestCreateRequest;
import com.ittracker.dto.ITRequestResponse;
import com.ittracker.service.ITRequestService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5501",
    "http://10.28.205.44:5501"
})
public class ITRequestController {

    private final ITRequestService requestService;

    public ITRequestController(ITRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public List<ITRequestResponse> getAllRequests() {
        return requestService.getAllRequests();
    }

    @GetMapping("/{requestNo}")
    public ITRequestResponse getRequestByNo(
        @PathVariable Long requestNo
    ) {
        return requestService.getRequestByNo(requestNo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ITRequestResponse createRequest(
        @RequestBody ITRequestCreateRequest request
    ) {
        return requestService.createRequest(request);
    }
    
    @PutMapping("/{requestNo}")
    public ITRequestResponse updateRequest(
            @PathVariable Long requestNo,
            @RequestBody ITRequestCreateRequest request) {
    
        return requestService.updateRequest(requestNo, request);
    }
    
    @DeleteMapping("/{requestNo}")
    public ResponseEntity<Void> deleteRequest(
        @PathVariable Long requestNo
    ) {
        requestService.deleteRequest(requestNo);
        return ResponseEntity.noContent().build();
    }
}