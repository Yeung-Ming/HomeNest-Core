package com.github.yeungluhyun.service.entity;

import java.util.Set;

import com.github.yeungluhyun.service.views.SerialUseIoView;

import jakarta.persistence.*;

/**
 * 设备
 */
@Entity
@Table(name = "device")
public class DeviceEntity extends BaseEntity {

    String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "switch_id")
    SwitchEntity switchEntity;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "serial_ids", joinColumns = @JoinColumn(name = "serial_id"),
               inverseJoinColumns = @JoinColumn(name = "device_id"))
    Set<SerialUseIoView> serials;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SwitchEntity getSwitchEntity() {
        return switchEntity;
    }

    public void setSwitchEntity(SwitchEntity switchEntity) {
        this.switchEntity = switchEntity;
    }


    public Set<SerialUseIoView> getSerials() {
        return serials;
    }

    public void setSerials(Set<SerialUseIoView> serials) {
        this.serials = serials;
    }
}
