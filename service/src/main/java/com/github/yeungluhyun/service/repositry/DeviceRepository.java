package com.github.yeungluhyun.service.repositry;

import java.util.List;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import org.springframework.data.jpa.repository.Query;

/**
 * DeviceRepository
 */
public interface DeviceRepository extends BaseRepository<DeviceEntity,Integer>{

    /**
     * 一次性加载全部未删除设备，并 join fetch 开关及引脚。
     * <p>关联在加载时即初始化，缓存实体自包含、无懒代理。</p>
     */
    @Query("select distinct d from DeviceEntity d " +
           "left join fetch d.switchEntity s " +
           "left join fetch s.doUse du " +
           "left join fetch du.piIo " +
           "left join fetch s.diUse di " +
           "left join fetch di.piIo " +
           "where d.deleted = false")
    List<DeviceEntity> findAllWithDeleteFalseFetchSwitch();

}
