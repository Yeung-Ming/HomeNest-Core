package com.github.yeungluhyun.service.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "driver_board")
public class DriverBoardEntity  extends BaseEntity{

    /**
     * 开发板名称
     */
    public String boardName;

    /**
     * 是否在运行平台
     */
    public boolean enable;

}
