package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.SwitchEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SwitchRepository extends BaseRepository<SwitchEntity, Integer> {


    @Query("""
        SELECT s FROM DeviceEntity d left join fetch SwitchEntity s  on s.id = d.switchEntity.id WHERE d.id =:deviceId 
    """)
    SwitchEntity getByDeviceId(@Param("deviceId")int deviceId);
}
