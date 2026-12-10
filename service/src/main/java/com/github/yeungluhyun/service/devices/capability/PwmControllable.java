package com.github.yeungluhyun.service.devices.capability;

/**
 * PWM 占空比能力（后续接入）。
 */
public interface PwmControllable {

    void setPwm(int channel, int duty);
}
