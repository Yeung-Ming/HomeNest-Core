package com.github.yeungluhyun.core.devices.roomlight.enums;

import lombok.Getter;

@Getter
public enum RoomLightEnum {
    RELAY_METHOD("relay"),
    DEVICE_NAME("房间灯");

    private final String name;

    RoomLightEnum(String name){
        this.name = name;
    }

}
