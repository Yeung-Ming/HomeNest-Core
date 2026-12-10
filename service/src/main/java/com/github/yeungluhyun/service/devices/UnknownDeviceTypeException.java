package com.github.yeungluhyun.service.devices;

/**
 * 工厂遇到未注册的设备类型 code 时抛出。
 */
public class UnknownDeviceTypeException extends RuntimeException {

    public UnknownDeviceTypeException(String typeCode) {
        super("未知设备类型: " + typeCode);
    }
}
