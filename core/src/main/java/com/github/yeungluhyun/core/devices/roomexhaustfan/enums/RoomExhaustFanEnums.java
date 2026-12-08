package com.github.yeungluhyun.core.devices.roomexhaustfan.enums;

import lombok.Getter;

@Getter
public enum RoomExhaustFanEnums {

    /**
     * GPIO 注册器类的名称
     */
    GPIO_REGISTER_BEAN("roomExhaustFanGpioRegistry"),

    SERIAL_REGISTER_BEAN("roomExhaustFanSerialIoRegistry"),

    DEVICE("房间换气扇");

    private final String name;

    RoomExhaustFanEnums(String name){
        this.name = name;
    }
}
