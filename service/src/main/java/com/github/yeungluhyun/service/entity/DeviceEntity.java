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

    public DeviceEntity(){}

    public DeviceEntity(int id) {
        super(id);
    }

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


}
