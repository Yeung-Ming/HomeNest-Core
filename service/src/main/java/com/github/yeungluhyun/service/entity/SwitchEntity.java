package com.github.yeungluhyun.service.entity;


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


    @Enumerated(EnumType.STRING)
    @Column(comment = "输出触发方式",nullable = false)
    TriggerMethod doTriggerMethod;


    @Enumerated(EnumType.STRING)
    @Column(comment = "输入触发方式",nullable = false)
    TriggerMethod diTriggerMethod;

    /**
     * 开关输入
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="di")
    public PiIoEntity diAddress;


    public PiIoEntity getDoAddress() {
        return doAddress;
    }

    public void setDoAddress(PiIoEntity doAddress) {
        this.doAddress = doAddress;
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

    public PiIoEntity getDiAddress() {
        return diAddress;
    }

    public void setDiAddress(PiIoEntity diAddress) {
        this.diAddress = diAddress;
    }
}