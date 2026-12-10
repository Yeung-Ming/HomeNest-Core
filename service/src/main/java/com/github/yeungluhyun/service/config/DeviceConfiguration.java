package com.github.yeungluhyun.service.config;

import java.util.List;

import com.github.yeungluhyun.service.devices.DeviceCreator;
import com.github.yeungluhyun.service.devices.DeviceFactory;
import com.github.yeungluhyun.service.devices.DeviceRegistry;
import com.github.yeungluhyun.service.devices.SwitchDeviceCreator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
