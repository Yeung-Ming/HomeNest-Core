package com.github.yeungluhyun.service.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/**
 * pi_io_list 的复合主键：串口 id + GPIO id。
 */
@Embeddable
public class SerialIoUseId implements Serializable {

    private long serialDeviceId;

    private long ioId;

    public SerialIoUseId() {
    }

    public SerialIoUseId(long serialDeviceId, long ioId) {
        this.serialDeviceId = serialDeviceId;
        this.ioId = ioId;
    }

    public long getSerialDeviceId() {
        return serialDeviceId;
    }

    public void setSerialDeviceId(long serialDeviceId) {
        this.serialDeviceId = serialDeviceId;
    }

    public long getIoId() {
        return ioId;
    }

    public void setIoId(long ioId) {
        this.ioId = ioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SerialIoUseId that)) return false;
        return serialDeviceId == that.serialDeviceId && ioId == that.ioId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(serialDeviceId, ioId);
    }
}
