package com.github.yeungluhyun.service.entity;


import jakarta.persistence.*;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.IdGeneratorType;
import org.hibernate.generator.Generator;
import org.hibernate.id.IdentifierGenerator;

@MappedSuperclass
public class BaseEntity {



    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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
