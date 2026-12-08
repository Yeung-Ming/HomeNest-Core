package com.github.yeungluhyun.service.entity;

import java.util.Set;

import com.github.yeungluhyun.service.views.SerialUseIoView;

import jakarta.persistence.*;

/**
 * 串口
 */
@Entity
@Table(name = "serial_device")
public class SerialEntity extends BaseEntity {

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "pi_io_list", joinColumns = @JoinColumn(table = "serial_device", name = "serial_device_id", referencedColumnName = "id"),
               inverseJoinColumns = @JoinColumn(table = "pi_io", name = "io_id", referencedColumnName = "id"),
              indexes = {
                  @Index(columnList = "serial_device_id,io_id",name = "join_id_index"),
                  @Index(columnList = "serial_device_id",name="sd_id_index"),
                  @Index(columnList = "io_id",name = "io_id_index")
                        })
    Set<SerialUseIoView> piIoList;

    /**
     * 串口IO地址
     */
    String comAddress;

    /**
     * 使用的GPIO
     *
     * @return
     */
    public Set<SerialUseIoView> getPiIoList() {
        return piIoList;
    }

    /**
     * 设置使用的GPIO
     *
     * @param piIoList
     */    public void setPiIoList(Set<SerialUseIoView> piIoList) {
        this.piIoList = piIoList;
    }

    /**
     * 串口地址
     *
     * @return
     */    public String getComAddress() {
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

}
