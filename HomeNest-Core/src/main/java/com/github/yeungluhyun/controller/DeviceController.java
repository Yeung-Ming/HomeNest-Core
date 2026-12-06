package com.github.yeungluhyun.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.github.yeungluhyun.response.ResponseData;
import com.github.yeungluhyun.response.Success;
import com.github.yeungluhyun.services.devices.DeviceService;

import jakarta.annotation.Resource;

/**
 * 设备增删改查接口
 */

@RestController
@RequestMapping("/device")
public class DeviceController {


    @Resource
    DeviceService deviceService;


    @GetMapping
    public ResponseData devices()
    {
        return new Success(deviceService.getAllDevice());

    }
}
