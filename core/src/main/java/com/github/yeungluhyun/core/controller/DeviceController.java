package com.github.yeungluhyun.core.controller;

import com.github.yeungluhyun.core.response.Error;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.yeungluhyun.core.response.ResponseData;
import com.github.yeungluhyun.core.response.Success;
import com.github.yeungluhyun.service.DeviceService;

import jakarta.annotation.Resource;

import java.util.concurrent.CompletableFuture;

/**
 * 设备增删改查接口
 */

@RestController
@RequestMapping("/device")
public class DeviceController {


    @Resource
    DeviceService deviceService;


    @GetMapping
    @Async
    public CompletableFuture<ResponseData> devices(@RequestParam final int pageNo, @RequestParam int pageSize)
    {

        if(pageSize == 0) CompletableFuture.supplyAsync(()->new Error("未传入分页条数"));


        return CompletableFuture.<ResponseData>supplyAsync(()->{
            int offset = pageNo -1 >=0 ? pageNo -1 : pageNo;

            return new Success(deviceService.getAllDevice(Pageable.ofSize(pageSize).withPage(offset)));
        })
                .exceptionally(s -> new Error(s.getMessage()));
    }
}
