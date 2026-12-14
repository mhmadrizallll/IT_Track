package com.ittracker.repository;

import com.ittracker.entity.ITRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ITRequestRepository
        extends JpaRepository<ITRequest, Long> {
}