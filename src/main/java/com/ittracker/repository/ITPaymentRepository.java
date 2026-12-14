package com.ittracker.repository;

import com.ittracker.entity.ITPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ITPaymentRepository
        extends JpaRepository<ITPayment, Long> {

    List<ITPayment> findByRequest_RequestNoOrderByPaymentIdAsc(
        Long requestNo
    );

    boolean existsByRequest_RequestNo(Long requestNo);

    void deleteByRequest_RequestNo(Long requestNo);
}