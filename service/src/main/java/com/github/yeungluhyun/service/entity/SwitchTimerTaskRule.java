package com.github.yeungluhyun.service.entity;


import cn.hutool.core.date.DateTime;
import jakarta.persistence.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

@Entity
@Table(name = "switch_timer_task_rule")
public class SwitchTimerTaskRule extends BaseEntity {
    @Transient
    public static final SimpleDateFormat smf = new SimpleDateFormat("HH:mm:ss");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    public DeviceEntity device;


    private int day;

    private String time;




    public int getDay() {
        return day;
    }


    public void setDay(int day) {
        if (day > 127) throw new IllegalArgumentException("星期一到星期天按照7位二进制，可填入的最大数字的127");
        this.day = day;
    }


    public Date getTime() throws  ParseException {
        return smf.parse(time);
    }

    public void setTime(String time)
    {
        try{
            smf.parse(time);
            this.time = time;
        }catch (ParseException e)
        {
            throw new IllegalArgumentException("时间格式不合格：必须使用"+this.getClass().getName()+".smf.format()进行格式化。格式：HH:mm:ss");
        }
    }

    public void setTime(Date  date)
    {
        time = smf.format(date);
    }



}
