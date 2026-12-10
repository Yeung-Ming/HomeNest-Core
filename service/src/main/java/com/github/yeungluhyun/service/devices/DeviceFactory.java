package com.github.yeungluhyun.service.devices;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.pi4j.context.Context;

/**
 * 注册表工厂：{@code String typeCode -> DeviceCreator}，按 code 路由到具体创建器。
 */
public final class DeviceFactory {

    private final Map<String, DeviceCreator> creators;

    public DeviceFactory(List<DeviceCreator> creatorList) {
        Map<String, DeviceCreator> map = new HashMap<>();
        for (DeviceCreator creator : creatorList) {
            DeviceCreator previous = map.put(creator.typeCode(), creator);
            if (previous != null)
                throw new IllegalStateException("设备类型被重复注册: " + creator.typeCode()
                        + "，冲突实现: " + previous.getClass().getName() + " / " + creator.getClass().getName());
        }
        this.creators = Collections.unmodifiableMap(map);
    }

    public AbstractDevice create(String typeCode, DeviceEntity deviceEntity, Context context) {
        DeviceCreator creator = creators.get(typeCode);
        if (creator == null) throw new UnknownDeviceTypeException(typeCode);
        AbstractDevice device = creator.create(deviceEntity, context);
        if (device.deviceEntity.id != deviceEntity.id)
            throw new IllegalStateException("创建器返回的设备 id 与实体不一致: " + deviceEntity.id);
        return device;
    }

    public boolean supports(String typeCode) {
        return creators.containsKey(typeCode);
    }
}
