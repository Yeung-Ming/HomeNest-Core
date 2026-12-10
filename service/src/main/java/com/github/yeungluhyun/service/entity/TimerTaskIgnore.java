package com.github.yeungluhyun.service.entity;

import jakarta.persistence.*;

import java.time.format.DateTimeFormatter;

@Entity
@Table(name = "timer_task_ignore")
public class TimerTaskIgnore extends BaseEntity{

    public static final DateTimeFormatter dtfm = DateTimeFormatter.ofPattern("yyyy-MM-dd");


    public String ignoreDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    public DeviceEntity device;

}
