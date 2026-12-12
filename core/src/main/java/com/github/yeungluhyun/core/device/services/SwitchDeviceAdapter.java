package com.github.yeungluhyun.core.device.services;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * 普通的开关设备
 */
@Service
public class SwitchDeviceAdapter extends NormalDeviceAdapter{
    @Override
    protected List<Callable<Object>> callables() {
        return List.of();
    }
}
