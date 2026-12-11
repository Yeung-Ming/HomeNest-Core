package com.github.yeungluhyun.core.device.services;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.service.devices.DeviceTypes;
import com.github.yeungluhyun.service.entity.*;
import com.github.yeungluhyun.service.repositry.PiIORepository;
import com.github.yeungluhyun.service.repositry.SwitchRepository;
import com.github.yeungluhyun.service.repositry.SwitchTimerTaskRuleRepository;
import com.github.yeungluhyun.service.repositry.TimerTaskIgnoreRepository;
import jakarta.annotation.Resource;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.PublicKey;
import java.util.Optional;

/**
 * 普通开关设备注册
 */
@Service
public class NormalDeviceAdapter implements DeviceRegistryAdapter {


    @Resource
    SwitchTimerTaskRuleRepository switchTimerTaskRuleRepository;

    @Resource
    DeviceService deviceService;

    @Resource
    SwitchRepository switchRepository;


    public static final String SWITCH_DI = "switch_di";
    public static final String SWITCH_DO = "switch_do";

    public static final String TRIGGER_DO = "trigger_do";
    public static final String TRIGGER_DI = "trigger_di";

    public static final String DEVICE_NAME = "deviceName";


    public static final String DEVICE_ID = "deviceId";


    public static final String TIMER_TASK = "timerTask";

    /**
     * 定时器执行在星期几
     */
    public static final String DAY_LIST = "dayListForTimerTask";

    public static final String TIMER_TASK_ID = "id";
    /**
     * 定时器启用
     */
    public static final String TIMER_TASK_ENABLE = "enable";
    /**
     * 定时器期望的开关状态
     */
    public static final String TIMER_TASK_HOPE = "taskHopeState";
    /**
     * 定时器期望
     */
    public static final String TIMER_TASK_DURATION = "taskDuration";
    /**
     * 定时器触发的具体时间
     */
    public static final String WHAT_TIME_TASK_TODO = "whatTime";

    /**
     * 忽略策略
     */
    public static final String IGNORE_PARAM = "ignoreParam";

    public static final String IGNORE_DATE = "ignoreDate";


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
        var timerTaskParam = Optional.of(requestBody.getJSONObject(TIMER_TASK)).orElse(new JSONObject());

        if (!StringUtils.hasText(doTriggerMethod)) throw new IllegalArgumentException("开关必须带上输出触发方式");

        if (switchDOid == null || switchDOid == 0) throw new IllegalArgumentException("开关必须有数字输出");


        if (switchDIid != null && switchDIid != 0 && (!requestBody.containsKey(TRIGGER_DI) || !StringUtils.hasText(requestBody.getString(TRIGGER_DI))))
            throw new IllegalArgumentException("有开关输入绑定的必须要设置触发方式");
        // 设备和设备开关IO
        var entity = new DeviceEntity(requestBody.getIntValue(DEVICE_ID));
        var switchEntity = entity.id > 0 ? switchRepository.getByDeviceId(entity.id) : new SwitchEntity();
        switchEntity.setDiAddress(switchDIid == null ? null : new PiIoEntity(switchDIid));
        switchEntity.setDoAddress(new PiIoEntity(switchDOid));
        switchEntity.setDiTriggerMethod(switchDIid == null ? null : TriggerMethod.valueOf(requestBody.getString(TRIGGER_DI)));
        switchEntity.setDoTriggerMethod(TriggerMethod.valueOf(requestBody.getString(TRIGGER_DO)));
        entity.setSwitchEntity(switchEntity);
        entity.setName(requestBody.getString(DEVICE_NAME));
        entity.setTypeCode(this.deviceType());

        // 设置定时器
        var timerTaskRule = switchTimerTaskRuleRepository.getByDeviceId(entity.id).orElse(new SwitchTimerTaskRule());
        timerTaskRule.enable = timerTaskParam.getBooleanValue(TIMER_TASK_ENABLE);
        if(timerTaskRule.enable){
            var dayList = timerTaskParam.getJSONArray(DAY_LIST);
            if (timerTaskRule.enable && dayList == null)
                throw new IllegalArgumentException("设置闹钟定时器必须拥有星期设置");
            else {
                var dayEnums = dayList.toList(SwitchTimerTaskRule.Day.class);
                timerTaskRule.setDay(dayToBit(dayEnums));
            }
            timerTaskRule.open = timerTaskParam.getBooleanValue(TIMER_TASK_HOPE);
            timerTaskRule.duration = timerTaskParam.getLongValue(TIMER_TASK_DURATION, 3000L);
            String time = timerTaskParam.getString(WHAT_TIME_TASK_TODO);
            if (timerTaskRule.enable && !StringUtils.hasText(time))
                throw new IllegalArgumentException("不允许没有设置时间的定时开关");
            timerTaskRule.setTime(time);
        }else timerTaskRule = null;


        return deviceService.save(entity, timerTaskRule);
    }



}
