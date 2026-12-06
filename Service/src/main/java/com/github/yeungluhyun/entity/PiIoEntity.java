package com.github.yeungluhyun.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "pi_io")
public class PiIoEntity extends BaseEntity{


    Integer address;

    IOFeature feature;


    @Enumerated(EnumType.STRING)
    TriggerMethod triggerMethod;
    
    

    String description;


    public PiIoEntity(long Id)
    {
        super(Id);
    }


    public Integer getAddress() {
        return address;
    }

    public void setAddress(Integer address) {
        this.address = address;
    }

    public IOFeature getFeature() {
        return feature;
    }

    public void setFeature(IOFeature feature) {
        this.feature = feature;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }


  public enum TriggerMethod{

        Hight,
        Low
    }

    public TriggerMethod getTriggerMethod() {
        return triggerMethod;
    }

    public void setTriggerMethod(TriggerMethod triggerMethod) {
        this.triggerMethod = triggerMethod;
    }
}
