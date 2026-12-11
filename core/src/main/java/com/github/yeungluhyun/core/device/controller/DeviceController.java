package com.github.yeungluhyun.core.device.controller;

import com.github.yeungluhyun.core.response.Error;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.yeungluhyun.core.response.ResponseData;
import com.github.yeungluhyun.core.response.Success;
import com.github.yeungluhyun.core.device.services.DeviceService;

import jakarta.annotation.Resource;

import java.util.concurrent.CompletableFuture;

/**
 * 设备增删改查接口
 */

@RestController
@RequestMapping("/device")
public class DeviceController {

    final AsyncTaskExecutor taskExecutor;

    @Resource
    DeviceService deviceService;

    public DeviceController(AsyncTaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }


    @GetMapping
    public CompletableFuture<ResponseData> devices(@RequestParam final int pageNo, @RequestParam int pageSize)
    {

        if(pageSize <= 0) return CompletableFuture.completedFuture(new Error("未传入分页条数"));

        return CompletableFuture.<ResponseData>supplyAsync(()->{
            int offset = Math.max(pageNo -1, 0);

            return new Success(deviceService.getAllDevice(Pageable.ofSize(pageSize).withPage(offset)));
        },taskExecutor)
                .exceptionally(s -> new Error(s.getMessage()));
    }
}
