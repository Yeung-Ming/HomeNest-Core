package com.github.yeungluhyun.service.devices.capability;

/**
 * 调速能力（对应房间换气扇的可控硅/RS232，后续接入）。
 */
public interface SpeedControllable {

    void setSpeed(int percent);
}
