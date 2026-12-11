package com.github.yeungluhyun.core.io.controller;

import com.github.yeungluhyun.core.io.services.IoService;
import com.github.yeungluhyun.core.response.Error;
import com.github.yeungluhyun.core.response.ResponseData;
import com.github.yeungluhyun.core.response.Success;
import jakarta.annotation.Resource;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/io")
public class IoController {

    final AsyncTaskExecutor taskExecutor;

    @Resource
    IoService ioService;

    public IoController(AsyncTaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    /**
     * 获取IO
     * @param driverBoard 预留扩展参数 （驱动板
     * @return
     */
    @GetMapping
    public CompletableFuture<ResponseData> getIo(@RequestParam(required = false) String driverBoard)
    {
        return CompletableFuture.<ResponseData>supplyAsync(()->new Success(ioService.getAllIo(driverBoard))
        ,taskExecutor).exceptionally(s ->  new Error(s.getMessage()));
    }
}
