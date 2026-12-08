package com.github.yeungluhyun.core.devices.toiletlight.enums;

import lombok.Getter;

@Getter
public enum ToiletLightEnums {

    DETAIL_DEFAULT_METHOD("relay"),

    DEVICE_NAME("厕所灯");

    private final String name;


    ToiletLightEnums(String name){
        this.name = name;
    }
}
