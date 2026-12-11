package com.github.yeungluhyun.service.config;

import java.util.List;

import com.github.yeungluhyun.service.devices.DeviceCreator;
import com.github.yeungluhyun.service.devices.DeviceFactory;
import com.github.yeungluhyun.service.devices.DeviceRegistry;
import com.github.yeungluhyun.service.devices.SwitchDeviceCreator;
import com.github.yeungluhyun.service.entity.SwitchTimerTaskRule;
import com.github.yeungluhyun.service.repositry.DeviceRepository;
import com.github.yeungluhyun.service.repositry.SwitchTimerTaskRuleRepository;
import com.github.yeungluhyun.service.repositry.TimerTaskIgnoreRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

/**
 * 装配设备工厂与实例缓存。Creator 是 Bean，设备实例不是 Bean。
 */

@Configuration
public class DeviceConfiguration {

    @Bean
    SwitchDeviceCreator switchDeviceCreator() {
        return new SwitchDeviceCreator();
    }

    @Bean
    DeviceFactory deviceFactory(List<DeviceCreator> creators) {
        return new DeviceFactory(creators);
    }

    @Bean
    DeviceRegistry deviceRegistry(DeviceFactory factory, Pi4jContextHolder holder) {
        return new DeviceRegistry(factory, holder.context());
    }




}
