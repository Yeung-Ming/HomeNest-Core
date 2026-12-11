package com.github.yeungluhyun.core.device.services;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.SwitchTimerTaskRule;

import java.util.List;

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




    default int dayToBit(List<SwitchTimerTaskRule.Day> days)
    {
        int result = 0;
        for(SwitchTimerTaskRule.Day day: days){
            result |= (1 << day.BitCode );
        }
        return result;
    }

}
