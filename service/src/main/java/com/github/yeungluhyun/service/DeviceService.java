package com.github.yeungluhyun.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

import com.github.yeungluhyun.service.devices.AbstractDevice;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.github.yeungluhyun.service.repositry.DeviceRepository;

import jakarta.annotation.Resource;

/**
 * DeviceService
 */
@Component
public class DeviceService<D extends AbstractDevice> {

    @Resource
    DeviceRepository deviceRepository;

    Semaphore semaphore = new Semaphore(1);

    final Set<D> devices = ConcurrentHashMap.newKeySet();


    public Set<D> getAllDevice(Pageable pageable) {


        try {
            semaphore.acquire();

            if (devices.isEmpty()) {
                var result = deviceRepository.findAll(pageable);
                if (result.isEmpty()) return Set.of();
                result.forEach(item ->{

                });
            }
            return devices.stream().skip(pageable.getOffset())
                    .limit(pageable.getPageSize()).collect(Collectors.toSet());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            semaphore.release();
        }

    }

}
