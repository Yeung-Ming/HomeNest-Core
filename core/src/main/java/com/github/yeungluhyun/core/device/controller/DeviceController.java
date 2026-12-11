package com.github.yeungluhyun.core.device.controller;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.core.device.services.DeviceRegistryAdapter;
import com.github.yeungluhyun.core.response.Error;
import com.github.yeungluhyun.service.devices.AbstractDevice;
import com.github.yeungluhyun.service.devices.DeviceCapability;
import com.github.yeungluhyun.service.devices.DeviceFactory;
import com.github.yeungluhyun.service.devices.DeviceRegistry;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.SwitchTimerTaskRule;
import com.github.yeungluhyun.service.entity.TimerTaskIgnore;
import com.github.yeungluhyun.service.repositry.SwitchTimerTaskRuleRepository;
import com.github.yeungluhyun.service.repositry.TimerTaskIgnoreRepository;
import jakarta.annotation.Resources;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.data.domain.Pageable;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import com.github.yeungluhyun.core.response.ResponseData;
import com.github.yeungluhyun.core.response.Success;
import com.github.yeungluhyun.core.device.services.DeviceService;

import jakarta.annotation.Resource;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;

/**
 * 设备增删改查接口
 */

@RestController
@RequestMapping("/device")
public class DeviceController {

    final String IGNORE_METHOD_CREATE = "create_ignore";
    final String IGNORE_METHOD_REMOVE = "remove_ignore";

    final AsyncTaskExecutor taskExecutor;

    @Resource
    TimerTaskIgnoreRepository timerTaskIgnoreRepository;

    @Resource
    SwitchTimerTaskRuleRepository switchTimerTaskRuleRepository;

    @Resource
    DeviceService deviceService;
    @Resource
    DeviceRegistry deviceRegistry;

    @Resource
    List<DeviceRegistryAdapter> adapters;

    public DeviceController(AsyncTaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }


    @GetMapping
    public CompletableFuture<ResponseData> devices(@RequestParam final int pageNo, @RequestParam int pageSize) {

        if (pageSize <= 0) return CompletableFuture.completedFuture(new Error("未传入分页条数"));

        return CompletableFuture.<ResponseData>supplyAsync(() -> {
                    int offset = Math.max(pageNo - 1, 0);
                    var devices = deviceService.getAllDevice(Pageable.ofSize(pageSize).withPage(offset));
                    var tasks = new CompletableFuture[devices.size()];
                    int i = 0;
                    var set = ConcurrentHashMap.newKeySet();
                    for (var device : devices) {
                        tasks[i] = (taskExecutor.submitCompletable(() -> {
                            var deviceInfo = deviceRegistry.get(device.id);
                            set.add(new LinkedHashMap() {{
                                put("id",device.id);
                                put("name", deviceInfo.deviceEntity.getName());
                                put("open", deviceInfo.isOpen());
                                put("deviceType", device.getTypeCode());
                            }});
                        }));
                        i++;
                    }
                    CompletableFuture.allOf(tasks);
                    return new Success(set);
                }, taskExecutor)
                .exceptionally(s -> new Error(s.getMessage()));
    }


    @PostMapping
    public CompletableFuture<ResponseData> device(@RequestBody JSONObject deviceRequestBody) {
        if (deviceRequestBody == null || deviceRequestBody.isEmpty())
            return CompletableFuture.<ResponseData>supplyAsync(() -> new Error("不合法的请求"));
        return CompletableFuture.<ResponseData>supplyAsync(() -> {
            var taskList = new ArrayList<CompletableFuture>();
            int i = 0;
            adapters.forEach(adapter -> {
                taskList.add(taskExecutor.<DeviceRegistryAdapter>submitCompletable(() ->
                        adapter.deviceType().equals(deviceRequestBody.get("deviceType")) ? adapter : null
                ).thenApplyAsync(a -> {
                    if (a == null) return null;
                    DeviceEntity   result=  adapter.registry(deviceRequestBody);
                    return result.id == 0 ? new Error("注册设备失败") : new Success(result);
                }));

            });
            CompletableFuture.allOf((CompletableFuture[]) taskList.toArray());
            return (ResponseData) taskList.stream().filter(s -> {
                        try {
                            return s.get() != null;
                        } catch (InterruptedException | ExecutionException e) {
                            throw new RuntimeException(e);
                        }
                    }).findFirst().get().resultNow();
        }, taskExecutor).exceptionally(e -> new Error(e.getMessage()));
    }

    @PostMapping("/ignore/{method}")
    public CompletableFuture<ResponseData> ignore(@PathVariable("method")String method,@RequestBody JSONObject ignoreRequestBody)
    {
        if(ignoreRequestBody == null || ignoreRequestBody.isEmpty())
            return CompletableFuture.supplyAsync(()->new Error("不合法的请求"));
        return CompletableFuture.<ResponseData>supplyAsync(()->{

            var deviceId = ignoreRequestBody.getInteger("deviceId");
            if(deviceId == null) throw new IllegalArgumentException("忽略定时设置没有对应的设备");
            String title = "";
            switch (method){
                case IGNORE_METHOD_CREATE ->{
                    title ="创建";
                    var ignoreDate = ignoreRequestBody.getString("ignoreDate");
                    if(!StringUtils.hasText(ignoreDate)) throw new IllegalArgumentException("忽略定时设置没有忽略日期");
                    var entity = new TimerTaskIgnore();
                    entity.device = new DeviceEntity(deviceId);
                    entity.ignoreDate = ignoreDate;
                    entity = timerTaskIgnoreRepository.save(entity);
                    if(entity.id <= 0) throw new IllegalStateException("设备"+deviceId+"创建忽略设置失败。");

                }
                case IGNORE_METHOD_REMOVE ->{
                    title="删除";
                    timerTaskIgnoreRepository.deleteByDeviceId(deviceId);
                }
            }
            var device = deviceService.getDevice(deviceId);
            if(device == null) throw new IllegalStateException("没有可以操作的设备");

            var rule =switchTimerTaskRuleRepository.getByDeviceId(deviceId)
                    .orElseThrow(() -> new IllegalStateException("设备" + deviceId + "不存在定时规则"));
            var ignore = timerTaskIgnoreRepository.getByDeviceId(deviceId).orElse(null);
            device.configSwitchTimerTask(rule,ignore,ignoreAfter ->{
               timerTaskIgnoreRepository.deleteById(ignoreAfter.id);
            });
            return new Success("设备"+deviceId+"成功"+title+"忽略规则。并重新启动定时器");
        },taskExecutor).exceptionally(t-> new Error(t.getMessage()));
    }

    /**
     * 操作
     *
     * @param deviceRequestBody
     * @return
     */
    @PostMapping("/operate")
    public CompletableFuture<ResponseData> operate(@RequestBody JSONObject deviceRequestBody) {
        if (deviceRequestBody == null || deviceRequestBody.isEmpty())
            return CompletableFuture.<ResponseData>supplyAsync(() -> new Error("不合法的请求"));

        return CompletableFuture.<ResponseData>supplyAsync(() -> {

            var deviceId = deviceRequestBody.getInteger("id");
            if (deviceId == null || deviceId == 0) throw new IllegalArgumentException("不合法的设备id，无法操作");

            var device = deviceService.getDevice(deviceId);
            if (device == null) throw new IllegalStateException("未注册的设备");

            var open = deviceRequestBody.getBooleanValue("deviceOpen"); // 开关

            var temporarySwitchTimer = deviceRequestBody.getJSONObject("temporaySwitchTask");

            // 开关设备
            var openFuture = taskExecutor.<Boolean>submitCompletable(() -> device.open(open));
            // 短时定时开关设备
            var temporarySwitchFuture = taskExecutor.submitCompletable(() -> {
                if (temporarySwitchTimer == null || temporarySwitchTimer.isEmpty())
                    return;
                var tOpen = temporarySwitchTimer.getBoolean("hopeSwitchStatus");
                var tt = temporarySwitchTimer.getLongValue("hopeHowLongChangeStatus");
                device.temporarySwitchTimerTask(tOpen, tt);
            });
            CompletableFuture.allOf(openFuture, temporarySwitchFuture);
            try {
                return openFuture.get() ? new Success() : new Error(device.deviceEntity.getName() + (open ? "开启" : "关闭") + "失败");
            } catch (InterruptedException | ExecutionException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }, taskExecutor).exceptionally(t -> new Error(t.getMessage()));
    }


}
