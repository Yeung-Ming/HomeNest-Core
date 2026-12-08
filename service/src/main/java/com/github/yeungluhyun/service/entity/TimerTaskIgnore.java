package com.github.yeungluhyun.service.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "timer_task_ignore")
public class TimerTaskIgnore extends BaseEntity{



    public String ignoreDate;



    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    public DeviceEntity device;

}
