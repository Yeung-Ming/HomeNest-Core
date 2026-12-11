package com.github.yeungluhyun.service.entity;

import com.github.yeungluhyun.service.views.IoUseView;
import jakarta.persistence.CascadeType;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * 串口 ↔ GPIO 连接表（pi_io_list）的显式实体。
 * 通过 @OneToMany + orphanRemoval 让串口保存/删除 GPIO 时同步维护 io_use_view。
 */
@Entity
@Table(name = "pi_io_list")
public class SerialIoUse {

    @EmbeddedId
    SerialIoUseId id;

    @MapsId("serialDeviceId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serial_device_id",
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    SerialEntity serial;

    @MapsId("ioId")
    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "io_id",
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    IoUseView ioUse;

    public SerialIoUseId getId() {
        return id;
    }

    public void setId(SerialIoUseId id) {
        this.id = id;
    }

    public SerialEntity getSerial() {
        return serial;
    }

    public void setSerial(SerialEntity serial) {
        this.serial = serial;
    }

    public IoUseView getIoUse() {
        return ioUse;
    }

    public void setIoUse(IoUseView ioUse) {
        this.ioUse = ioUse;
    }
}
