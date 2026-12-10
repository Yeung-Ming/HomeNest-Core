package com.github.yeungluhyun.service.devices;

/**
 * 设备类型 code 字符串常量。
 * <p>DB 里 {@code device.type_code} 存裸字符串，开发侧引用本类常量，避免手写字面量。</p>
 */
public final class DeviceTypes {

    private DeviceTypes() {
    }

    public static final String SWITCH = "switch";

    // 后续类型随「新增类型」一起加，不要提前占位，避免工厂查到无实现的 code：
    // public static final String SPEEDER = "speeder";
    // public static final String PWM     = "pwm";
    // public static final String RS485   = "rs485";
}
