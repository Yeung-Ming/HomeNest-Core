package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.SwitchTimerTaskRule;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SwitchTimerTaskRuleRepository extends BaseRepository<SwitchTimerTaskRule,Integer> {



    Optional<SwitchTimerTaskRule> getByDeviceId(@Param("deviceId")int deviceId);
}
