package com.github.yeungluhyun.service.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "pi_io")
public class PiIoEntity extends BaseEntity {


    Integer address;

    @Enumerated(EnumType.STRING)
    IOFeature feature;


    String description;

    String driverBoard;


    public PiIoEntity(long Id) {
        super(Id);
    }

    public PiIoEntity() {
    }

    public Integer getAddress() {
        return address;
    }

    public void setAddress(Integer address) {
        this.address = address;
    }

    public IOFeature getFeature() {
        return feature;
    }

    public void setFeature(IOFeature feature) {
        this.feature = feature;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDriverBoard() {
        return driverBoard;
    }

    public void setDriverBoard(String driverBoard) {
        this.driverBoard = driverBoard;
    }


}
