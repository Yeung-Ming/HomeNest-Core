package com.github.yeungluhyun.service.devices;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.pi4j.context.Context;

/**
 * 设备实例缓存：{@code deviceId -> AbstractDevice}，同一设备只此一份，长期复用。
 */
public final class DeviceRegistry {

    private final Map<Integer, AbstractDevice> instances = new ConcurrentHashMap<>();
    private final DeviceFactory factory;
    private final Context context;

    public DeviceRegistry(DeviceFactory factory, Context context) {
        this.factory = factory;
        this.context = context;
    }

    public AbstractDevice get(DeviceEntity deviceEntity) {
        return instances.computeIfAbsent(deviceEntity.id,
                id -> factory.create(deviceEntity.getTypeCode(), deviceEntity, context));
    }

    public AbstractDevice get(Integer deviceId) {
        return instances.get(deviceId);
    }

    /**
     * 设备删除/更新时失效。失效前先释放定时器与 GPIO 句柄。
     */
    public void evict(Integer deviceId) {
        AbstractDevice removed = instances.remove(deviceId);
        if (removed != null) removed.close();
    }

    public void closeAll() {
        instances.values().forEach(AbstractDevice::close);
        instances.clear();
    }
}
