package com.github.yeungluhyun.views;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "serial_use_io_view")
public class SerialUseIoView  {


    @EmbeddedId
    private SerialUseIoId id = new SerialUseIoId();

    public SerialUseIoId getId() {
        return id;
    }

    public void setId(SerialUseIoId id) {
        this.id = id;
    }


    

    
}
