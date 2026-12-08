package com.github.yeungluhyun.core.devices.roomexhaustfan.registries;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.RoomExhaustFanEnums;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.DigitalOutput;
import com.pi4j.io.gpio.digital.DigitalOutputConfigBuilder;
import com.pi4j.io.gpio.digital.DigitalState;
import org.springframework.stereotype.Component;


/**
 * 继电器GPIO注册
 *
 */
@Component
public class RoomExhaustFanGpioRegistry extends AbstractGpioRegistry<DigitalOutput> {


    private static final String IO_ID = "silicon-control-power";

    private static final Integer PIN_ADDRESS = 18;

    @Override
    public String deviceName() {
        return RoomExhaustFanEnums.DEVICE.getName();
    }

    @Override
    protected  DigitalOutput gpioRegistry(Context context) throws RuntimeException {

        return context.create(DigitalOutputConfigBuilder.newInstance(context)
                    .id(IO_ID)
                    .address(PIN_ADDRESS)
                    .shutdown(DigitalState.LOW)
                    .initial(DigitalState.LOW));
    }
}
