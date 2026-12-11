package com.github.yeungluhyun.service.entity;

import java.util.Set;

import jakarta.persistence.*;

/**
 * 串口
 */
@Entity
@Table(name = "serial_device")
public class SerialEntity extends BaseEntity {

    /**
     * 串口使用的 GPIO。通过连接实体级联维护 io_use_view：
     * 新增/删除 SerialIoUse 时，同步新增/删除对应 io_use_view 行。
     */
    @OneToMany(mappedBy = "serial", fetch = FetchType.LAZY,
            cascade = CascadeType.ALL, orphanRemoval = true)
    Set<SerialIoUse> piIoList;

    /**
     * 串口IO地址
     */
    String comAddress;

    /**
     * 使用的GPIO
     *
     * @return
     */
    public Set<SerialIoUse> getPiIoList() {
        return piIoList;
    }

    /**
     * 设置使用的GPIO
     *
     * @param piIoList
     */
    public void setPiIoList(Set<SerialIoUse> piIoList) {
        this.piIoList = piIoList;
    }

    /**
     * 串口地址
     *
     * @return
     */
    public String getComAddress() {
        return comAddress;
    }

    /**
     * 设置串口地址
     *
     * @param comAddress
     */
    public void setComAddress(String comAddress) {
        this.comAddress = comAddress;
    }

    /**
     * 所属 device 落库拿到 id 后，由业务层补写 io_use_view.device_id。
     */
    public void linkDevice(Integer deviceId) {
        if (piIoList != null) {
            piIoList.forEach(item -> item.getIoUse().setDeviceId(deviceId));
        }
    }

}
