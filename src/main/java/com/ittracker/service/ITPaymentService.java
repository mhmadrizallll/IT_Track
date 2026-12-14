package com.ittracker.service;

import com.ittracker.dto.ITPaymentCreateRequest;
import com.ittracker.dto.ITPaymentResponse;
import com.ittracker.entity.ITPayment;
import com.ittracker.entity.ITRequest;
import com.ittracker.repository.ITPaymentRepository;
import com.ittracker.repository.ITRequestRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ITPaymentService {

    private final ITPaymentRepository paymentRepository;
    private final ITRequestRepository requestRepository;

    public ITPaymentService(
            ITPaymentRepository paymentRepository,
            ITRequestRepository requestRepository) {
        this.paymentRepository = paymentRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public List<ITPaymentResponse> getAllPayments() {
        return paymentRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ITPaymentResponse> getPaymentsByRequest(Long requestNo) {

        if (!requestRepository.existsById(requestNo)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + requestNo
            );
        }

        return paymentRepository
            .findByRequest_RequestNoOrderByPaymentIdAsc(requestNo)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public ITPaymentResponse createPayment(ITPaymentCreateRequest dto) {

        ITRequest request = requestRepository.findById(dto.reqno())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + dto.reqno()
            ));

        ITPayment payment = new ITPayment();

        payment.setRequest(request);
        payment.setPaymentDescription(dto.pdesc());
        payment.setInvoiceNumber(dto.invno());
        payment.setInvoiceDate(dto.invdate());
        payment.setPaymentAmount(dto.amount());
        payment.setExpectedPaymentDate(dto.expdate());
        payment.setPaymentProgress(dto.progress());
        payment.setActualPaymentDate(dto.actdate());
        payment.setRemarks(dto.remarks());

        return toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public ITPaymentResponse updatePayment(
            Long paymentId,
            ITPaymentCreateRequest dto) {

        ITPayment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Pembayaran tidak ditemukan: " + paymentId
            ));

        ITRequest request = requestRepository.findById(dto.reqno())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + dto.reqno()
            ));

        payment.setRequest(request);
        payment.setPaymentDescription(dto.pdesc());
        payment.setInvoiceNumber(dto.invno());
        payment.setInvoiceDate(dto.invdate());
        payment.setPaymentAmount(dto.amount());
        payment.setExpectedPaymentDate(dto.expdate());
        payment.setPaymentProgress(dto.progress());
        payment.setActualPaymentDate(dto.actdate());
        payment.setRemarks(dto.remarks());

        return toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public void deletePayment(Long paymentId) {

        ITPayment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Pembayaran tidak ditemukan: " + paymentId
            ));

        paymentRepository.delete(payment);
    }

    private ITPaymentResponse toResponse(ITPayment p) {

        return new ITPaymentResponse(
            p.getPaymentId(),
            p.getRequest().getRequestNo(),
            p.getPaymentDescription(),
            p.getInvoiceNumber(),
            p.getInvoiceDate(),
            p.getPaymentAmount(),
            p.getExpectedPaymentDate(),
            p.getPaymentProgress(),
            p.getActualPaymentDate(),
            p.getRemarks()
        );
    }
}