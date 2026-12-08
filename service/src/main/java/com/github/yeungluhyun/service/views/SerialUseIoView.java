package com.github.yeungluhyun.service.views;

import com.github.yeungluhyun.service.entity.BaseEntity;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "serial_use_io_view")
public class SerialUseIoView extends BaseEntity {


    @EmbeddedId
    private SerialUseIoId id = new SerialUseIoId();

    public SerialUseIoId getId() {
        return id;
    }

    public void setId(SerialUseIoId id) {
        this.id = id;
    }


    

    
}
