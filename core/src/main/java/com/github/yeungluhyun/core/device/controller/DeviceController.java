package com.github.yeungluhyun.core.device.controller;

import com.alibaba.fastjson2.JSONObject;
import com.github.yeungluhyun.core.device.services.DeviceRegistryAdapter;
import com.github.yeungluhyun.core.response.Error;
import com.github.yeungluhyun.service.devices.AbstractDevice;
import com.github.yeungluhyun.service.devices.DeviceRegistry;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import jakarta.annotation.Resources;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.data.domain.Pageable;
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

    final AsyncTaskExecutor taskExecutor;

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
                    var result = adapter.registry(deviceRequestBody);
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
                    })/*findFirst().orElseThrow(() -> new IllegalStateException("不支持的设备类型"));*/
                    .findFirst().get().resultNow();
        }, taskExecutor).exceptionally(e -> new Error(e.getMessage()));
    }
}
