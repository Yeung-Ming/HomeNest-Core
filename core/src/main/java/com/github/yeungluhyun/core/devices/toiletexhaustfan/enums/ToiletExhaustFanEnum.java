package com.github.yeungluhyun.core.devices.toiletexhaustfan.enums;

import lombok.Getter;

@Getter
public enum ToiletExhaustFanEnum {

    DEFAULT_METHOD_NAME("relay"),

    DEVICE_NAME("厕所换气扇");

    private final String name;
    ToiletExhaustFanEnum(String name){
        this.name = name;
    }
}
