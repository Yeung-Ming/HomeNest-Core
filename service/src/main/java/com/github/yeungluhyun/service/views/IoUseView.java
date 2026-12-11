package com.github.yeungluhyun.service.views;

import com.github.yeungluhyun.service.entity.PiIoEntity;
import jakarta.persistence.Column;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "io_use_view")
public class IoUseView {

    /** GPIO 的 pi_io.id；一个 GPIO 只会被一个主体占用 */
    @Id
    @Column(name = "io_id")
    public long ioId;

    /** switch 行 = device.id；串口行 = 所属 device.id（无归属时为空） */
    @Column(name = "device_id")
    public Long deviceId;

    /** 只读回读：io_use_view.io_id -> pi_io.id */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "io_id", referencedColumnName = "id",
            insertable = false, updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    PiIoEntity piIo;

    public long getIoId() {
        return ioId;
    }

    public void setIoId(long ioId) {
        this.ioId = ioId;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public PiIoEntity getPiIo() {
        return piIo;
    }

    public void setPiIo(PiIoEntity piIo) {
        this.piIo = piIo;
    }
}
