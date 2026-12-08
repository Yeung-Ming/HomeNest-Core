package com.github.yeungluhyun.service.views;


import com.github.yeungluhyun.service.entity.PiIoEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

//@Entity
//@Table(name = "input_trigger")
public class InputTrigger {


//    @ManyToOne
//    @JoinColumn(name = "input_id")
    public PiIoEntity input;






    public PiIoEntity getInput() {
        return input;
    }

    public void setInput(PiIoEntity input) {
        this.input = input;
    }
}
