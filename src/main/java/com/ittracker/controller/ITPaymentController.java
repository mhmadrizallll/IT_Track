package com.ittracker.controller;

import com.ittracker.dto.ITPaymentCreateRequest;
import com.ittracker.dto.ITPaymentResponse;
import com.ittracker.service.ITPaymentService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5501",
    "http://10.28.205.44:5501"
})
public class ITPaymentController {

    private final ITPaymentService paymentService;

    public ITPaymentController(ITPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public List<ITPaymentResponse> getAllPayments() {
        return paymentService.getAllPayments();
    }

    @GetMapping("/request/{requestNo}")
    public List<ITPaymentResponse> getPaymentsByRequest(
            @PathVariable Long requestNo) {
        return paymentService.getPaymentsByRequest(requestNo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ITPaymentResponse createPayment(
            @RequestBody ITPaymentCreateRequest request) {
        return paymentService.createPayment(request);
    }

    @PutMapping("/{paymentId}")
    public ITPaymentResponse updatePayment(
            @PathVariable Long paymentId,
            @RequestBody ITPaymentCreateRequest request) {
        return paymentService.updatePayment(paymentId, request);
    }

    @DeleteMapping("/{paymentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayment(@PathVariable Long paymentId) {
        paymentService.deletePayment(paymentId);
    }
}