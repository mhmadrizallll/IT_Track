package com.ittracker.repository;

import com.ittracker.entity.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AppSettingRepository
        extends JpaRepository<AppSetting, String> {
}