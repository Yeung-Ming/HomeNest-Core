package com.github.yeungluhyun.service.config;

import com.github.yeungluhyun.service.repositry.DeviceRepository;
import com.github.yeungluhyun.service.repositry.SwitchTimerTaskRuleRepository;
import com.github.yeungluhyun.service.repositry.TimerTaskIgnoreRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.core.annotation.Order;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

@Component
@Startup(Integer.MAX_VALUE)
public class DeviceRegistryPostConstruct implements StartUpTask{
    @Resource
    DeviceRepository deviceRepository;

    @Resource
    AsyncTaskExecutor asyncTaskExecutor;

    @Resource
    SwitchTimerTaskRuleRepository switchTimerTaskRuleRepository;

    @Resource
    TimerTaskIgnoreRepository timerTaskIgnoreRepository;

    @Resource
    com.github.yeungluhyun.service.devices.DeviceRegistry deviceRegistry;


    @Override
    public void execute() {
        var devices = deviceRepository.findAllWithDeleteFalseFetchSwitch();
        devices.forEach(device ->{
            asyncTaskExecutor.submit(() ->{
                var timerTaskRule = switchTimerTaskRuleRepository.getByDeviceId(device.id).orElse(null);
                var timerTaskIgnore = timerTaskIgnoreRepository.getByDeviceId(device.id).orElse(null);

                var deviceOperator = deviceRegistry.get(device);

                deviceOperator.registryIo();

                deviceOperator.configSwitchTimerTask(timerTaskRule,timerTaskIgnore,ignoreAfter ->
                        timerTaskIgnoreRepository.deleteById(ignoreAfter.id));
            });
        });
    }
}
