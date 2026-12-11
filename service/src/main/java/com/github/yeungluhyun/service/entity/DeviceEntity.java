package com.github.yeungluhyun.service.entity;

import java.util.Set;

import jakarta.persistence.*;

/**
 * 设备
 */
@Entity
@Table(name = "device")
public class DeviceEntity extends BaseEntity {

    String name;

    @Column(name = "type_code")
    String typeCode;              // 存 "switch"，开发侧引用 DeviceTypes.SWITCH

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "switch_id")
    SwitchEntity switchEntity;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "serial_ids",
            joinColumns = @JoinColumn(name = "device_id", referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "serial_id", referencedColumnName = "id"))
    Set<SerialEntity> serials;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    public SwitchEntity getSwitchEntity() {
        return switchEntity;
    }

    public void setSwitchEntity(SwitchEntity switchEntity) {
        this.switchEntity = switchEntity;
    }


    public Set<SerialEntity> getSerials() {
        return serials;
    }

    public void setSerials(Set<SerialEntity> serials) {
        this.serials = serials;
    }
}
