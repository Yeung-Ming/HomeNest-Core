package com.github.yeungluhyun.core.device.services;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.service.entity.DeviceEntity;

public interface DeviceRegistryAdapter {

    /**
     * 设备类型
     * @return not null
     */
    String deviceType();

    /**
     * 注册
     * @param requestBody
     */
    DeviceEntity registry(JSONObject requestBody) ;




}
