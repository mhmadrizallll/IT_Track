
package com.ittracker.service;

import com.ittracker.dto.ITBulkImportRequest;
import com.ittracker.dto.ITRequestImportItem;
import com.ittracker.dto.ITPaymentImportItem;

import com.ittracker.entity.ITRequest;
import com.ittracker.entity.ITPayment;

import com.ittracker.repository.ITRequestRepository;
import com.ittracker.repository.ITPaymentRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;

@Service
public class ITImportService {

    private final ITRequestRepository requestRepository;
    private final ITPaymentRepository paymentRepository;
    private final EntityManager entityManager;

    public ITImportService(
            ITRequestRepository requestRepository,
            ITPaymentRepository paymentRepository,
            EntityManager entityManager) {

        this.requestRepository = requestRepository;
        this.paymentRepository = paymentRepository;
        this.entityManager = entityManager;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importBulk(ITBulkImportRequest data) {

        if (data == null) {
            throw badRequest("Data import tidak boleh kosong.");
        }

        var requests = data.requests() == null
                ? java.util.List.<ITRequestImportItem>of()
                : data.requests();

        var payments = data.payments() == null
                ? java.util.List.<ITPaymentImportItem>of()
                : data.payments();

        if (requests.isEmpty() && payments.isEmpty()) {
            throw badRequest("Tidak ada data untuk diimport.");
        }

        Set<Long> requestNumbers = new HashSet<>();
        Set<Long> paymentIds = new HashSet<>();

        // 1. Validasi nomor Request
        for (ITRequestImportItem item : requests) {

            if (item.no() == null || item.no() <= 0) {
                throw badRequest(
                    "Nomor Request wajib diisi dan harus lebih besar dari 0."
                );
            }

            if (!requestNumbers.add(item.no())) {
                throw badRequest(
                    "Nomor Request duplikat dalam Excel: " + item.no()
                );
            }
        }

        // 2. Validasi Payment
        for (ITPaymentImportItem item : payments) {

            if (item.reqno() == null || item.reqno() <= 0) {
                throw badRequest(
                    "Nomor Request pada Payment wajib diisi."
                );
            }

            if (item.paymentId() != null) {

                if (item.paymentId() <= 0) {
                    throw badRequest(
                        "Payment ID harus lebih besar dari 0."
                    );
                }

                if (!paymentIds.add(item.paymentId())) {
                    throw badRequest(
                        "Payment ID duplikat dalam Excel: "
                        + item.paymentId()
                    );
                }

                if (!paymentRepository.existsById(item.paymentId())) {
                    throw badRequest(
                        "Payment ID tidak ditemukan di Oracle: "
                        + item.paymentId()
                    );
                }
            }
        }

        int requestInserted = 0;
        int requestUpdated = 0;
        int paymentInserted = 0;
        int paymentUpdated = 0;

        // 3. Proses Request terlebih dahulu
        for (ITRequestImportItem item : requests) {

            ITRequest existing = requestRepository
                    .findById(item.no())
                    .orElse(null);

            if (existing == null) {

                insertRequestWithExplicitNumber(item);
                requestInserted++;

            } else {

                updateRequest(existing, item);
                requestUpdated++;
            }
        }

        // 4. Pastikan seluruh relasi Payment tersedia
        for (ITPaymentImportItem item : payments) {

            boolean existsInOracle =
                    requestRepository.existsById(item.reqno());

            boolean existsInExcel =
                    requestNumbers.contains(item.reqno());

            if (!existsInOracle && !existsInExcel) {
                throw badRequest(
                    "Request No " + item.reqno()
                    + " untuk Payment tidak ditemukan."
                );
            }
        }

        // 5. Proses Payment
        for (ITPaymentImportItem item : payments) {

            ITRequest request = requestRepository
                    .findById(item.reqno())
                    .orElseThrow(() -> badRequest(
                        "Request tidak ditemukan: " + item.reqno()
                    ));

            ITPayment payment;

            if (item.paymentId() == null) {

                payment = new ITPayment();
                paymentInserted++;

            } else {

                payment = paymentRepository
                        .findById(item.paymentId())
                        .orElseThrow(() -> badRequest(
                            "Payment tidak ditemukan: "
                            + item.paymentId()
                        ));

                paymentUpdated++;
            }

            payment.setRequest(request);
            payment.setPaymentDescription(item.pdesc());
            payment.setInvoiceNumber(item.invno());
            payment.setInvoiceDate(item.invdate());
            payment.setPaymentAmount(item.amount());
            payment.setExpectedPaymentDate(item.expdate());
            payment.setPaymentProgress(item.progress());
            payment.setActualPaymentDate(item.actdate());
            payment.setRemarks(item.remarks());

            paymentRepository.save(payment);
        }

        // 6. Flush seluruh perubahan ke database
entityManager.flush();

// 7. Sinkronisasi sequence setelah import
synchronizeRequestSequence();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("success", true);
        result.put("message", "Import berhasil.");
        result.put("requestInserted", requestInserted);
        result.put("requestUpdated", requestUpdated);
        result.put("paymentInserted", paymentInserted);
        result.put("paymentUpdated", paymentUpdated);

        return result;
    }

    private void insertRequestWithExplicitNumber(
            ITRequestImportItem item) {

        String sql = """
            INSERT INTO IT_REQUESTS (
                REQUEST_NO,
                FACTORY,
                ITEM,
                REQUEST_TYPE,
                CATEGORY,
                DEPARTMENT,
                REQUESTER,
                PIC,
                REQUEST_DATE,
                ITEM_DESCRIPTION,
                QUANTITY,
                CURRENCY_CODE,
                ESTIMATED_COST,
                ACTUAL_COST,
                BPM_NUMBER,
                BPM_STATUS,
                PO_NUMBER,
                VENDOR,
                PROCUREMENT_STATUS,
                PROJECT_STATUS,
                EXPECTED_DELIVERY_DATE,
                ACTUAL_DELIVERY_DATE,
                ACCEPTANCE_STATUS,
                EXPECTED_COMPLETION_DATE,
                ACTUAL_COMPLETION_DATE,
                PENDING_ACTION,
                REMARKS,
                VERSION_NO,
                CREATED_AT,
                UPDATED_AT
            ) VALUES (
                :no,
                :factory,
                :item,
                :rtype,
                :category,
                :dept,
                :requester,
                :pic,
                :reqdate,
                :description,
                :qty,
                :cur,
                :est,
                :act,
                :bpm,
                :bpmst,
                :po,
                :vendor,
                :procst,
                :projst,
                :expdel,
                :actdel,
                :accept,
                :expcomp,
                :actcomp,
                :pending,
                :remarks,
                0,
                SYSTIMESTAMP,
                SYSTIMESTAMP
            )
            """;

        Query query = entityManager.createNativeQuery(sql);

        query.setParameter("no", item.no());
        query.setParameter("factory", item.factory());
        query.setParameter("item", item.item());
        query.setParameter("rtype", item.rtype());
        query.setParameter("category", item.category());
        query.setParameter("dept", item.dept());
        query.setParameter("requester", item.requester());
        query.setParameter("pic", item.pic());
        query.setParameter("reqdate", item.reqdate());
        query.setParameter("description", item.desc());
        query.setParameter("qty", item.qty());
        query.setParameter("cur", item.cur());
        query.setParameter("est", item.est());
        query.setParameter("act", item.act());
        query.setParameter("bpm", item.bpm());
        query.setParameter("bpmst", item.bpmst());
        query.setParameter("po", item.po());
        query.setParameter("vendor", item.vendor());
        query.setParameter("procst", item.procst());
        query.setParameter("projst", item.projst());
        query.setParameter("expdel", item.expdel());
        query.setParameter("actdel", item.actdel());
        query.setParameter("accept", item.accept());
        query.setParameter("expcomp", item.expcomp());
        query.setParameter("actcomp", item.actcomp());
        query.setParameter("pending", item.pending());
        query.setParameter("remarks", item.remarks());

        query.executeUpdate();
    }

    private void updateRequest(
            ITRequest request,
            ITRequestImportItem item) {

        request.setFactory(item.factory());
        request.setItem(item.item());
        request.setRequestType(item.rtype());
        request.setCategory(item.category());
        request.setDepartment(item.dept());
        request.setRequester(item.requester());
        request.setPic(item.pic());
        request.setRequestDate(item.reqdate());
        request.setItemDescription(item.desc());
        request.setQuantity(item.qty());
        request.setCurrencyCode(item.cur());
        request.setEstimatedCost(item.est());
        request.setActualCost(item.act());
        request.setBpmNumber(item.bpm());
        request.setBpmStatus(item.bpmst());
        request.setPoNumber(item.po());
        request.setVendor(item.vendor());
        request.setProcurementStatus(item.procst());
        request.setProjectStatus(item.projst());
        request.setExpectedDeliveryDate(item.expdel());
        request.setActualDeliveryDate(item.actdel());
        request.setAcceptanceStatus(item.accept());
        request.setExpectedCompletionDate(item.expcomp());
        request.setActualCompletionDate(item.actcomp());
        request.setPendingAction(item.pending());
        request.setRemarks(item.remarks());

        requestRepository.save(request);
    }
    
    private void synchronizeRequestSequence() {

    Number maxRequestNo = (Number) entityManager
            .createNativeQuery("""
                SELECT NVL(MAX(REQUEST_NO), 0)
                FROM IT_REQUESTS
            """)
            .getSingleResult();

    Number sequenceNextValue = (Number) entityManager
            .createNativeQuery("""
                SELECT LAST_NUMBER
                FROM USER_SEQUENCES
                WHERE SEQUENCE_NAME = 'IT_REQUEST_NO_SEQ'
            """)
            .getSingleResult();

    long maxNo = maxRequestNo.longValue();
    long nextNo = sequenceNextValue.longValue();

    // Tidak perlu sinkronisasi jika sequence sudah lebih besar.
    if (nextNo > maxNo) {
        return;
    }

    /*
     * maxNo berasal dari database dan sudah berupa long,
     * bukan input bebas dari pengguna.
     *
     * Konsumsi sequence sampai mencapai nomor terbesar
     * yang sudah digunakan oleh tabel.
     */
    String plsql = """
        DECLARE
            v_next NUMBER;
        BEGIN
            LOOP
                SELECT IT_REQUEST_NO_SEQ.NEXTVAL
                INTO v_next
                FROM DUAL;

                EXIT WHEN v_next >= %d;
            END LOOP;
        END;
        """.formatted(maxNo);

    entityManager.createNativeQuery(plsql).executeUpdate();
}

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }
}
