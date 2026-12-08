package com.github.yeungluhyun.core.devices.toiletlight.registies;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.devices.toiletlight.enums.ToiletLightEnums;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.DigitalOutput;
import org.springframework.stereotype.Component;

/**
 * 厕所灯 IO 注册
 */
@Component
public class ToiletLightRelayIoRegistry extends AbstractGpioRegistry<DigitalOutput> {
    @Override
    public String deviceName() {
        return ToiletLightEnums.DEVICE_NAME.getName();
    }

    @Override
    protected DigitalOutput gpioRegistry(Context context) throws RuntimeException {
        return context.dout().create(25);
    }
}
