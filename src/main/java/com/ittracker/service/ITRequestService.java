package com.ittracker.service;

import com.ittracker.dto.ITRequestCreateRequest;
import com.ittracker.dto.ITRequestResponse;
import com.ittracker.entity.ITRequest;
import com.ittracker.repository.ITPaymentRepository;
import com.ittracker.repository.ITRequestRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ITRequestService {

    private final ITRequestRepository requestRepository;
    private final ITPaymentRepository paymentRepository;

    public ITRequestService(
        ITRequestRepository requestRepository,
        ITPaymentRepository paymentRepository) {
    this.requestRepository = requestRepository;
    this.paymentRepository = paymentRepository;
}

    @Transactional(readOnly = true)
    public List<ITRequestResponse> getAllRequests() {
        return requestRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ITRequestResponse getRequestByNo(Long requestNo) {
        ITRequest request = requestRepository.findById(requestNo)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + requestNo
            ));

        return toResponse(request);
    }

    @Transactional
    public ITRequestResponse createRequest(
        ITRequestCreateRequest dto
    ) {
        ITRequest request = new ITRequest();

        request.setFactory(dto.factory());
        request.setItem(dto.item());
        request.setRequestType(dto.rtype());
        request.setCategory(dto.category());
        request.setDepartment(dto.dept());
        request.setRequester(dto.requester());
        request.setPic(dto.pic());
        request.setRequestDate(dto.reqdate());
        request.setItemDescription(dto.desc());
        request.setQuantity(dto.qty());
        request.setCurrencyCode(dto.cur());
        request.setEstimatedCost(dto.est());
        request.setActualCost(dto.act());
        request.setBpmNumber(dto.bpm());
        request.setBpmStatus(dto.bpmst());
        request.setPoNumber(dto.po());
        request.setVendor(dto.vendor());
        request.setProcurementStatus(dto.procst());
        request.setProjectStatus(dto.projst());
        request.setExpectedDeliveryDate(dto.expdel());
        request.setActualDeliveryDate(dto.actdel());
        request.setAcceptanceStatus(dto.accept());
        request.setExpectedCompletionDate(dto.expcomp());
        request.setActualCompletionDate(dto.actcomp());
        request.setPendingAction(dto.pending());
        request.setRemarks(dto.remarks());

        ITRequest saved = requestRepository.save(request);

        return toResponse(saved);
    }
    
    @Transactional
    public ITRequestResponse updateRequest(
            Long requestNo,
            ITRequestCreateRequest dto) {
    
        ITRequest request = requestRepository.findById(requestNo)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + requestNo
            ));
    
        request.setFactory(dto.factory());
        request.setItem(dto.item());
        request.setRequestType(dto.rtype());
        request.setCategory(dto.category());
        request.setDepartment(dto.dept());
        request.setRequester(dto.requester());
        request.setPic(dto.pic());
        request.setRequestDate(dto.reqdate());
        request.setItemDescription(dto.desc());
        request.setQuantity(dto.qty());
        request.setCurrencyCode(dto.cur());
        request.setEstimatedCost(dto.est());
        request.setActualCost(dto.act());
        request.setBpmNumber(dto.bpm());
        request.setBpmStatus(dto.bpmst());
        request.setPoNumber(dto.po());
        request.setVendor(dto.vendor());
        request.setProcurementStatus(dto.procst());
        request.setProjectStatus(dto.projst());
        request.setExpectedDeliveryDate(dto.expdel());
        request.setActualDeliveryDate(dto.actdel());
        request.setAcceptanceStatus(dto.accept());
        request.setExpectedCompletionDate(dto.expcomp());
        request.setActualCompletionDate(dto.actcomp());
        request.setPendingAction(dto.pending());
        request.setRemarks(dto.remarks());
    
        ITRequest updated = requestRepository.save(request);
    
        return toResponse(updated);
    }
    
    @Transactional
    public void deleteRequest(Long requestNo) {
    
        ITRequest request = requestRepository.findById(requestNo)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Request tidak ditemukan: " + requestNo
            ));
    
        if (paymentRepository.existsByRequest_RequestNo(requestNo)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Request tidak dapat dihapus karena masih memiliki data pembayaran."
            );
        }
    
        requestRepository.delete(request);
    }

    private ITRequestResponse toResponse(ITRequest r) {
        return new ITRequestResponse(
            r.getRequestNo(),
            r.getFactory(),
            r.getItem(),
            r.getRequestType(),
            r.getCategory(),
            r.getDepartment(),
            r.getRequester(),
            r.getPic(),
            r.getRequestDate(),
            r.getItemDescription(),
            r.getQuantity(),
            r.getCurrencyCode(),
            r.getEstimatedCost(),
            r.getActualCost(),
            r.getBpmNumber(),
            r.getBpmStatus(),
            r.getPoNumber(),
            r.getVendor(),
            r.getProcurementStatus(),
            r.getProjectStatus(),
            r.getExpectedDeliveryDate(),
            r.getActualDeliveryDate(),
            r.getAcceptanceStatus(),
            r.getExpectedCompletionDate(),
            r.getActualCompletionDate(),
            r.getPendingAction(),
            r.getRemarks()
        );
    }
}