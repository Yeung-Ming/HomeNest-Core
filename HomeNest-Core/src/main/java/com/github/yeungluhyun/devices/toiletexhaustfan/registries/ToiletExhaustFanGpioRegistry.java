package com.github.yeungluhyun.devices.toiletexhaustfan.registries;

import com.github.yeungluhyun.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.devices.toiletexhaustfan.enums.ToiletExhaustFanEnum;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.DigitalOutput;
import org.springframework.stereotype.Component;

/**
 * 厕所灯继电器 IO
 */
@Component
public class ToiletExhaustFanGpioRegistry extends AbstractGpioRegistry<DigitalOutput> {

    public static final Integer PIN_ADDRESS = 24;

    @Override
    public String deviceName() {
        return ToiletExhaustFanEnum.DEVICE_NAME.getName();
    }

    @Override
    protected DigitalOutput gpioRegistry(Context context) throws RuntimeException {
        return context.dout().create(PIN_ADDRESS);
    }
}
