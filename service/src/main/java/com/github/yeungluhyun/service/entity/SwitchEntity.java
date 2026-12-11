package com.github.yeungluhyun.service.entity;


import jakarta.persistence.*;

/**
 * 开关
 */
@Entity
@Table(name = "switch")
public class SwitchEntity extends BaseEntity {


    /**
     * 开关输出占用的 IO：switch.do -> io_use_view.io_id
     */
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "do", referencedColumnName = "io_id",
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    IoUseView doUse;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    TriggerMethod doTriggerMethod;


    @Enumerated(EnumType.STRING)
    TriggerMethod diTriggerMethod;

    /**
     * 开关输入占用的 IO：switch.di -> io_use_view.io_id
     */
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "di", referencedColumnName = "io_id",
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    IoUseView diUse;


    public SwitchEntity(int id) {
        super(id);
    }

    public SwitchEntity(){}

    /**
     * 兼容 Pi4J 绑定：从 doUse 取回 pi_io。
     */
    public PiIoEntity getDoAddress() {
        return doUse == null ? null : doUse.getPiIo();
    }

    public void setDoAddress(PiIoEntity doAddress) {
        if (doAddress == null) {
            this.doUse = null;
            return;
        }
        if (this.doUse == null || this.doUse.getIoId() != doAddress.id) {
            IoUseView use = new IoUseView();
            use.setIoId(doAddress.id);
            this.doUse = use;
        }
    }

    public TriggerMethod getDoTriggerMethod() {
        return doTriggerMethod;
    }

    public void setDoTriggerMethod(TriggerMethod doTriggerMethod) {
        this.doTriggerMethod = doTriggerMethod;
    }

    public TriggerMethod getDiTriggerMethod() {
        return diTriggerMethod;
    }

    public void setDiTriggerMethod(TriggerMethod diTriggerMethod) {
        this.diTriggerMethod = diTriggerMethod;
    }

    /**
     * 兼容 Pi4J 绑定：从 diUse 取回 pi_io。
     */
    public PiIoEntity getDiAddress() {
        return diUse == null ? null : diUse.getPiIo();
    }

    public void setDiAddress(PiIoEntity diAddress) {
        if (diAddress == null) {
            this.diUse = null;
            return;
        }
        if (this.diUse == null || this.diUse.getIoId() != diAddress.id) {
            IoUseView use = new IoUseView();
            use.setIoId(diAddress.id);
            this.diUse = use;
        }
    }

    public IoUseView getDoUse() {
        return doUse;
    }

    public void setDoUse(IoUseView doUse) {
        this.doUse = doUse;
    }

    public IoUseView getDiUse() {
        return diUse;
    }

    public void setDiUse(IoUseView diUse) {
        this.diUse = diUse;
    }

    /**
     * device 落库拿到 id 后，由业务层补写 io_use_view.device_id。
     */
    public void linkDevice(int deviceId) {
        if (doUse != null) doUse.setDeviceId(deviceId);
        if (diUse != null) diUse.setDeviceId(deviceId);
    }
}
