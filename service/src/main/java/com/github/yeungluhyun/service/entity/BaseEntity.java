package com.github.yeungluhyun.service.entity;


import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.IdGeneratorType;
import org.hibernate.generator.Generator;
import org.hibernate.id.IdentifierGenerator;

@MappedSuperclass
public class BaseEntity {



    @Id
    public long id;

    @Version
    public int version;


    @ColumnDefault("false")
    @Column(nullable=false)
    public Boolean deleted = false;

    public BaseEntity(long id) {
        this.id = id;
    }

    public BaseEntity() {
    }
}
