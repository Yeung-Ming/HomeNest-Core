package com.github.yeungluhyun.service.devices;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.pi4j.context.Context;

/**
 * 一种设备类型对应一个实现，负责装配该类型所需的硬件依赖。
 */
public interface DeviceCreator {

    /**
     * 返回本创建器负责的设备类型 code，例如 {@link DeviceTypes#SWITCH}。
     */
    String typeCode();

    /**
     * 由一行设备记录创建出对应的设备对象。
     * <p>调用方只面向 {@link AbstractDevice}，无需知道具体子类。</p>
     */
    AbstractDevice create(DeviceEntity deviceEntity, Context context);
}
