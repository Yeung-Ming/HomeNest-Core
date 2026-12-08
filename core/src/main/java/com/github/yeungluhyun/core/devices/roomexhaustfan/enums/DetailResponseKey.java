package com.github.yeungluhyun.core.devices.roomexhaustfan.enums;

import lombok.Getter;

@Getter
public enum DetailResponseKey {

    VOLTAGE_PERCENTAGE("voltagePercentage"),

    POWER_STATE("state");

    private final String key;

    DetailResponseKey(String key){
        this.key = key;
    }
}
