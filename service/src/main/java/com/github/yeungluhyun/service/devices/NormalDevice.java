package com.github.yeungluhyun.service.devices;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.pi4j.context.Context;

/**
 * 普通的开关设备
 */
public class NormalDevice extends AbstractDevice{
    public NormalDevice(DeviceEntity deviceEntity, Context context) {
        super(deviceEntity, context);
    }
}
