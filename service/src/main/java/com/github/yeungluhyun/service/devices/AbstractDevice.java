package com.github.yeungluhyun.service.devices;

import java.text.MessageFormat;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;

import  com.github.yeungluhyun.service.entity.*;

import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;


public abstract class AbstractDevice {

    Timer openTimer;

    Timer closeTimer;

    /**
     * 设备实体
     */
    DeviceEntity deviceEntity;

    /**
     * 树莓派上下文
     */
    Context context;

    /**
     * 开关输出
     */
    DigitalOutput switchOutput;

    /**
     * 开关输入
     */
    DigitalInput switchInput;

    public AbstractDevice(DeviceEntity deviceEntity, Context context) {
        this.deviceEntity = deviceEntity;
        this.context = context;
    }

    /**
     * 开关状态
     */
    private static volatile boolean open;


    public Boolean open(boolean open) throws IllegalAccessError {

        if (deviceEntity.getSwitchEntity() == null)
            throw new IllegalAccessError(deviceEntity.getName() + "未绑定开关");

        try {
            if (switchOutput == null)
                switchOutput = context.dout().create(deviceEntity.getSwitchEntity().doAddress.getAddress());
            if (switchInput == null && this.deviceEntity.getSwitchEntity() != null && deviceEntity.getSwitchEntity().getDiAddress() != null) {
                switchInput = context.din().create(deviceEntity.getSwitchEntity().diAddress.getAddress());
                // 绑定输入
                switchInput.addListener(this::switchListener);
            }

            switch (deviceEntity.getSwitchEntity().getDiTriggerMethod()) {
                case TriggerMethod.Height -> {
                    switchOutput = open ? switchOutput.high() : switchOutput.low();
                }
                case TriggerMethod.Low -> {
                    switchOutput = open ? switchOutput.low() : switchOutput.high();
                }
                default ->
                        throw new IllegalAccessError(deviceEntity.getName() + "TriggerMethod is null  触发方式未定义");
            }

            this.open = open;


        } catch (Exception exception) {
            throw new IllegalAccessError(MessageFormat.format("IO开启失败:%s", exception.getMessage()));
        }

        return open;
    }

    /**
     * 开关输入监听
     *
     * @param digitalStateChangeEvent
     */
    protected void switchListener(DigitalStateChangeEvent digitalStateChangeEvent) {
        if (TriggerMethod.isHight(this.deviceEntity.getSwitchEntity().getDiTriggerMethod())) {
            open = digitalStateChangeEvent.state().isHigh();
        } else if (TriggerMethod.isLow(this.deviceEntity.getSwitchEntity().getDiTriggerMethod())) {
            open = digitalStateChangeEvent.state().isLow();
        }

    }


    public Boolean isOpen() {
        return open;
    }


    /**
     * 短时间内定时开关
     * @param time 单位毫秒
     */
    public void temporarySwitchTimerTask(boolean open, long time) {

        var timer = new Timer(this.deviceEntity.getName() + "定时开关："+(open?"开":"关")+"设备");
        var task = new TimerTask() {

            @Override
            public void run() {
                open(open);
            }
        };
        timer.schedule(task, time);

        if (open) openTimer = timer;
        else closeTimer = timer;
    }





}
