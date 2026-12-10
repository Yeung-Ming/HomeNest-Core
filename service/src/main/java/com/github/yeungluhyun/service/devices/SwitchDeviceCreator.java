package com.github.yeungluhyun.service.devices;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.pi4j.context.Context;

/**
 * 普通开关类型的创建器。
 */
public final class SwitchDeviceCreator implements DeviceCreator {

    @Override
    public String typeCode() {
        return DeviceTypes.SWITCH;
    }

    @Override
    public AbstractDevice create(DeviceEntity deviceEntity, Context context) {
        // switchEntity 已在缓存填充时 join fetch，此处直接读，不碰懒加载
        if (deviceEntity.getSwitchEntity() == null)
            throw new IllegalStateException("开关设备 \"" + deviceEntity.getName() + "\" 未绑定开关");
        return new NormalDevice(deviceEntity, context);
    }
}
