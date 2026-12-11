package com.github.yeungluhyun.service.entity;


import cn.hutool.core.date.DateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 开关规则表
 * 同一个设备只能有开和关两种规则。
 */
@Entity
@Table(name = "switch_timer_task_rule")
public class SwitchTimerTaskRule extends BaseEntity {
    @Transient
    public static final SimpleDateFormat smf = new SimpleDateFormat("HH:mm[:ss]");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    public DeviceEntity device;


    private int day;


    private String time;

    /**
     * 持续时间
     */
    public long duration;

    /**
     * 开或关
     */
    public boolean open;


    public int getDay() {
        return day;
    }

    public boolean enable;

    /**
     * 星期几
     *
     * @param day 小于127的整数（7位二进制 1代表一个星期中要触发的天 0代表一个星期中要忽略的天）
     */
    public void setDay(int day) {
        if (day > 127) throw new IllegalArgumentException("星期一到星期天按照8位二进制，可填入的最大数字的127");
        this.day = day;
    }

    /**
     * 几点钟
     *
     * @return
     * @throws ParseException
     */
    public Date getTime() throws ParseException {
        return smf.parse(time);
    }

    public String getTimeString() {
        return time;
    }

    /**
     * 几点钟
     *
     * @param time
     */
    public void setTime(String time) {
        try {
            smf.parse(time);
            this.time = time;
        } catch (ParseException e) {
            throw new IllegalArgumentException("时间格式不合格：必须使用" + this.getClass().getName() + ".smf.format()进行格式化。格式：HH:mm:ss");
        }
    }

    /**
     * 几点钟
     *
     * @param time
     */
    public void setTime(Date time) {
        this.time = smf.format(time);
    }


    public enum Day{
        MONDAY("周一",0),
        TUESDAY("周二",1),
        WEDNESDAY("周三",2),
        THURSDAY("周四",3),
        FRIDAY("周五",4),
        SATURDAY("周六",5),
        SUNDAY("周日",6);
        public final String Description;
        @JsonIgnore
        public final Integer BitCode;
        Day(String description,Integer bitCode) {
            Description = description;
            BitCode = bitCode;
        }



        public static List<Day> toList()
        {
            return List.of(MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY,SUNDAY);
        }
    }

}