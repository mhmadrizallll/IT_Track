package com.ittracker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "IT_TRACKER_APP_SETTINGS")
@Getter
@Setter
public class AppSetting {

    @Id
    @Column(name = "SETTING_KEY")
    private String settingKey;

    @Column(name = "SETTING_VALUE")
    private String settingValue;
}