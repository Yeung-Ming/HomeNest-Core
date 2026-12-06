package com.github.yeungluhyun.services.devices;

import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import com.github.yeungluhyun.entity.DeviceEntity;
import com.github.yeungluhyun.repositry.DeviceRepository;

import jakarta.annotation.Resource;

/**
 * DeviceService
 */
@Component
public class DeviceService {

    @Resource
    DeviceRepository deviceRepository;


    Set<DeviceEntity> deviceEntities = new LinkedHashSet<>();


    public Set<DeviceEntity> getAllDevice()
    {
        return Set.of();
    }

}
