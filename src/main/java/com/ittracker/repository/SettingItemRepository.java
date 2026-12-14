package com.ittracker.repository;

import com.ittracker.entity.SettingItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SettingItemRepository
        extends JpaRepository<SettingItem, Long> {

    List<SettingItem> findByListKeyOrderBySortOrderAsc(String listKey);

    void deleteByListKey(String listKey);
}