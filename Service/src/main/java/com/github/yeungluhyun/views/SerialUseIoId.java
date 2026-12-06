package com.github.yeungluhyun.views;

import jakarta.persistence.Embeddable;

/**
 * SerialUseIoId
 */
@Embeddable
public class SerialUseIoId {


    private Long serialDeviceId;


    private Long ioId;


    public Long getSerialDeviceId() {
        return serialDeviceId;
    }

    public void setSerialDeviceId(Long serialDeviceId) {
        this.serialDeviceId = serialDeviceId;
    }

    public Long getIoId() {
        return ioId;
    }

    public void setIoId(Long ioId) {
        this.ioId = ioId;
    }

}
