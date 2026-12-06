package com.github.yeungluhyun.entity;


import jakarta.persistence.*;

/**
 * 开关
 */
@Entity
@Table(name = "switch")
public class SwitchEntity extends BaseEntity{


    /**
     * 开关输出
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "do")
    public PiIoEntity doAddress;

    /**
     * 开关输入
     */

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="di")
    public PiIoEntity diAddress;






}
