package com.github.yeungluhyun.core.devices.roomlight.registies;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.devices.roomlight.enums.RoomLightEnum;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.DigitalOutput;
import org.springframework.stereotype.Component;

/**
 * 房间灯继电器控制 IO
 */
@Component
public class RoomLightIoRegistry extends AbstractGpioRegistry<DigitalOutput> {

    public static final Integer IO_ADDRESS = 23;

    @Override
    public String deviceName() {
        return RoomLightEnum.DEVICE_NAME.getName();
    }

    @Override
    protected DigitalOutput gpioRegistry(Context context) throws RuntimeException {
        return context.dout().create(IO_ADDRESS);
    }
}
