package com.github.yeungluhyun.services.devices;

import java.text.MessageFormat;

import com.github.yeungluhyun.entity.*;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.DigitalOutput;


public abstract class AbstractDevice {

    /**
     * 设备实体
     */
    DeviceEntity deviceEntity;

    /**
     * 树莓派上下文
     */
    Context context;

    /**
     *  开关输出
     */
    DigitalOutput switchOutput;

    public AbstractDevice(DeviceEntity deviceEntity, Context context) {
        this.deviceEntity = deviceEntity;
        this.context = context;
    }

    /**
     * 开关状态
     */
    private boolean open ;

    public Boolean open(boolean open) throws IllegalAccessError {
        try {
            if (switchOutput == null)
                switchOutput = context.dout().create(deviceEntity.getSwitchEntity().doAddress.getAddress());

            switch (deviceEntity.getSwitchEntity().doAddress.getTriggerMethod()) {
                case PiIoEntity.TriggerMethod.Hight -> {
                    switchOutput = open?  switchOutput.high() : switchOutput.low();
                    open = switchOutput.isHigh();

                }
                case PiIoEntity.TriggerMethod.Low -> {
                    switchOutput = open ? switchOutput.low(): switchOutput.high();
                    open = switchOutput.isLow();
                }
                default -> throw new IllegalAccessError(deviceEntity.getName() + "TriggerMethod is null  触发方式未定义");

            }

        } catch (Exception exception) {
            throw new IllegalAccessError(MessageFormat.format("IO开启失败:%s", exception.getMessage()));
        }

        return open;

    }

    public Boolean isOpen() {
        return open;
    }

}
