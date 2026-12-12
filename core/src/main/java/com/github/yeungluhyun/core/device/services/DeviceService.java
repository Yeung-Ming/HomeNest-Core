package com.github.yeungluhyun.core.device.services;

import java.sql.SQLDataException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

import cn.hutool.core.bean.BeanUtil;
import com.github.yeungluhyun.service.devices.AbstractDevice;
import com.github.yeungluhyun.service.devices.DeviceRegistry;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.SwitchEntity;
import com.github.yeungluhyun.service.entity.SwitchTimerTaskRule;
import com.github.yeungluhyun.service.entity.TimerTaskIgnore;
import com.github.yeungluhyun.service.repositry.SwitchTimerTaskRuleRepository;
import com.github.yeungluhyun.service.repositry.TimerTaskIgnoreRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.github.yeungluhyun.service.repositry.DeviceRepository;
import com.github.yeungluhyun.service.repositry.SwitchRepository;

import jakarta.annotation.Resource;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * DeviceService
 */
@Component
public class DeviceService {

    @Resource
    DeviceRepository deviceRepository;

    @Resource
    SwitchRepository switchRepository;

    @Resource
    DeviceRegistry deviceRegistry;

    @Resource
    SwitchTimerTaskRuleRepository switchTimerTaskRuleRepository;

    @Resource
    TimerTaskIgnoreRepository timerTaskIgnoreRepository;

    Semaphore semaphore = new Semaphore(1);

    final Set<DeviceEntity> deviceEntities = ConcurrentHashMap.newKeySet();


    public Set<DeviceEntity> getAllDevice(Pageable pageable) {
        try {
            semaphore.acquire();
            ensureDevicesLoaded();
            return deviceEntities.stream().skip(pageable.getOffset())
                    .limit(pageable.getPageSize()).collect(Collectors.toSet());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            semaphore.release();
        }

    }

    /** 行 → 设备对象。走内存缓存，命中时 0 SQL。 */
    public AbstractDevice getDevice(Integer id) {
        DeviceEntity entity;
        try {
            semaphore.acquire();
            ensureDevicesLoaded();
            entity = deviceEntities.stream().filter(d -> d.id == id).findFirst().orElse(null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } finally {
            semaphore.release();
        }
        if (entity == null)
            throw new IllegalStateException("获取设备失败：设备不存在");
        return deviceRegistry.get(entity);
    }

    public DeviceEntity save(DeviceEntity entity){return this.save(entity,null,null);}




    @Transactional(rollbackOn = Exception.class)
    public DeviceEntity save(DeviceEntity entity, SwitchTimerTaskRule switchTimerTaskRule, List<Callable<Object>> delegate) {
        // 先保存 switch：doUse/diUse 会级联写入 io_use_view
        SwitchEntity switchEntity = entity.getSwitchEntity();
        if (switchEntity != null) {
            switchEntity = switchRepository.save(switchEntity);
            entity.setSwitchEntity(switchEntity);
        }

        var result = deviceRepository.save(entity);
        if (result.id < 1) throw new IllegalStateException("新增/更新 设备\"" + entity.getName() + "\"失败");

        // device id 已生成，补写 io_use_view.device_id
        if (result.getSwitchEntity() != null) {
            result.getSwitchEntity().linkDevice(result.id);
            switchRepository.save(result.getSwitchEntity());
        }
        if(switchTimerTaskRule!= null) {
            if(switchTimerTaskRule.device == null || switchTimerTaskRule.device.id <=0 ) switchTimerTaskRule.device = result;
            switchTimerTaskRule = switchTimerTaskRuleRepository.save(switchTimerTaskRule);
            if(switchTimerTaskRule.id <=0) throw new IllegalStateException("长期定时开关保存异常");
        }

        if(delegate!= null) {

               delegate.forEach(item-> {
                   try {
                       item.call();
                   } catch (Exception e) {
                       throw new RuntimeException(e);
                   }
               });

        }


        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                TransactionSynchronization.super.afterCompletion(status);
                try {
                    semaphore.acquire();
                    deviceEntities.clear();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                } finally {
                    semaphore.release();
                }
            }
        });

        deviceRegistry.evict(result.id);   // result 即持久化后的设备 id，evict 覆盖「新增 id 落库前为 0」的问题
        return result;
    }

    @Transactional(rollbackOn = SQLDataException.class)
    public DeviceEntity update(DeviceEntity entity) {
        if (entity == null || entity.id == 0)
            throw new IllegalArgumentException("更新失败：不合法设备");
        var old = deviceRepository.findById(entity.id).orElse(null);
        if (old == null || old.deleted) throw new IllegalStateException("更新失败:设备以不存在");

        BeanUtil.copyProperties(entity, old);

        return save(old);

    }

    /** 仅当缓存为空时，一次性加载全部设备（join fetch 开关关联）。调用方须已持有 semaphore。 */
    private void ensureDevicesLoaded() {
        if (!deviceEntities.isEmpty()) return;
        var devices = deviceRepository.findAllWithDeleteFalseFetchSwitch();
        deviceEntities.addAll(devices);
       for(var device : devices)deviceRegistry.get(device);
    }

}
