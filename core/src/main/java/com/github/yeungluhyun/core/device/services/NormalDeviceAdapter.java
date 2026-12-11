package com.github.yeungluhyun.core.device.services;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.service.devices.DeviceTypes;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.PiIoEntity;
import com.github.yeungluhyun.service.entity.SwitchEntity;
import com.github.yeungluhyun.service.entity.TriggerMethod;
import com.github.yeungluhyun.service.repositry.PiIORepository;
import jakarta.annotation.Resource;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 普通开关设备注册
 */
@Service
public class NormalDeviceAdapter implements DeviceRegistryAdapter {


    @Resource
    PiIORepository ioRepository;

    @Resource
    DeviceService deviceService;


    public static final String SWITCH_DI = "switch_di";
    public static final String SWITCH_DO = "switch_do";

    public static final String TRIGGER_DO = "trigger_do";
    public static final String TRIGGER_DI = "trigger_di";

    public static final String DEVICE_NAME = "deviceName";

    @Override
    public String deviceType() {
        return DeviceTypes.SWITCH;
    }

    @Override
    public DeviceEntity registry(JSONObject requestBody) {
        if (!requestBody.containsKey(DEVICE_NAME) || !StringUtils.hasText(requestBody.getString(DEVICE_NAME)))
            throw new IllegalArgumentException("不允许空设备名称");
        var switchDIid = requestBody.getInteger(SWITCH_DI);
        var switchDOid = requestBody.getInteger(SWITCH_DO);
        var doTriggerMethod = requestBody.getString(TRIGGER_DO);
        if (!StringUtils.hasText(doTriggerMethod)) throw new IllegalArgumentException("开关必须带上输出触发方式");

        if (switchDOid == null || switchDOid == 0) throw new IllegalArgumentException("开关必须有数字输出");


        if (switchDIid != null && switchDIid != 0 && (!requestBody.containsKey(TRIGGER_DI) || !StringUtils.hasText(requestBody.getString(TRIGGER_DI))))
            throw new IllegalArgumentException("有开关输入绑定的必须要设置触发方式");

        var entity = new DeviceEntity();
        var switchEntity = new SwitchEntity();
        switchEntity.setDiAddress(switchDIid == null ? null : new PiIoEntity(switchDIid));
        switchEntity.setDoAddress(new PiIoEntity(switchDOid));
        switchEntity.setDiTriggerMethod(switchDIid == null ? null : TriggerMethod.valueOf(requestBody.getString(TRIGGER_DI)));
        switchEntity.setDoTriggerMethod(TriggerMethod.valueOf(requestBody.getString(TRIGGER_DO)));
        entity.setSwitchEntity(switchEntity);
        entity.setName(requestBody.getString(DEVICE_NAME));
        entity.setTypeCode(this.deviceType());

        return deviceService.save(entity);
    }


}
