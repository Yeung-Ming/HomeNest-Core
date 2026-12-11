package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.TimerTaskIgnore;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TimerTaskIgnoreRepository extends BaseRepository<TimerTaskIgnore,Integer> {


    Optional<TimerTaskIgnore> getByDeviceId(@Param("deviceId")int deviceId);



    int deleteByDeviceId(@Param("deviceId")int deviceId);
}
