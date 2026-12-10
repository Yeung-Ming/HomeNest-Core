package com.github.yeungluhyun.service.devices;

/**
 * 设备不支持所请求的能力/操作时抛出。
 */
public class UnsupportedDeviceOperationException extends RuntimeException {

    public UnsupportedDeviceOperationException(long deviceId, String capability) {
        super("设备 " + deviceId + " 不支持操作/能力: " + capability);
    }
}
