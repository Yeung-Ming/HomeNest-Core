package com.github.yeungluhyun.core.controller;


import cn.hutool.core.bean.BeanUtil;
import com.github.yeungluhyun.core.context.AbstractClassSubClassFinder;
import com.github.yeungluhyun.core.context.RegistersBeanConfig;
import com.github.yeungluhyun.core.context.extension.AbstractExtensionBase;
import com.github.yeungluhyun.core.context.extension.info.AbstractDeviceDetail;
import com.github.yeungluhyun.core.context.extension.operate.AbstractDeviceOperate;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.github.yeungluhyun.core.response.ResponseData;
import com.github.yeungluhyun.core.response.Success;
import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Async;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;


@RestController
@CrossOrigin(origins = "*")
@Slf4j
public class RaspberryPiController {

    public static final Integer MAX_ASYNC_PROCESSOR_NUM = 10; //最大异步数量

    @Resource
    RegistersBeanConfig registersBeanConfig;
    @Resource
    AbstractClassSubClassFinder abstractClassSubClassFinder;



    /**
     * 设备列表
     *
     * @return data 为设备名称列表
     */
    @GetMapping
    public ResponseData devices() {
        var result = registersBeanConfig.getModules()
                .stream()
                .map(module -> BeanUtil.beanToMap(module, new LinkedHashMap<>(), false, false));

        return new Success(result);
    }

    /**
     * 设备详情
     *
     * @param name 操控的设备名称
     */
    @GetMapping("/{name}")
    @Async
    public CompletableFuture<? extends ResponseData> detail(@PathVariable String name) {
        var beans = abstractClassSubClassFinder.getSubClassBeans(AbstractDeviceDetail.class);
        if (beans.isEmpty()) throw new ServiceException("没有设备详情的相关代码");

        var executor = Executors.newFixedThreadPool(Integer.min(beans.size(), MAX_ASYNC_PROCESSOR_NUM));

        // 1. 先收集所有匹配的 Future（并行执行）
        List<CompletableFuture<Map.Entry<String, Map<String, Object>>>> futures = beans.values().stream()
                .filter(abstractDeviceDetail -> {
                    checkTheModuleIsRegistered(abstractDeviceDetail);
                    return abstractDeviceDetail.deviceName().equals(name);
                })
                .map(abstractDeviceDetail -> CompletableFuture.supplyAsync(() ->
                                Map.entry(abstractDeviceDetail.resultName(), abstractDeviceDetail.detail()),
                        executor
                ).exceptionally(e ->
                        Map.entry(abstractDeviceDetail.resultName(),
                                new HashMap<>() {{
                                    put("msg", e.getMessage() + "\n" + e.getLocalizedMessage());
                                }})
                ))
                .toList();

        // 2. 等待全部完成，合并结果
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (existing, newVal) -> {
                                    existing.putAll(newVal);
                                    return existing;
                                },
                                ConcurrentHashMap::new
                        )))
                .thenApply(methodResults -> {
                    Map<String, Object> finalResult = new HashMap<>() {{
                        put("deviceName", name);
                        put("methodResult", methodResults);
                    }};
                    return new Success(finalResult);
                })
                .whenComplete((r, e) -> executor.shutdownNow());
    }


    /**
     * 操作设备
     *
     * @param name 操作的设备名称
     * @param body 操作设备需要的参数
     * @return 操作成功则返回成功返回并附带上操作设备需要的参数；操作失败则返回失败原因
     */
    @PostMapping("/{name}")
    @Async
    public CompletableFuture<? extends ResponseData> operate(
            @PathVariable String name,
            @RequestBody Map<String, Object> body) {

        var beans = abstractClassSubClassFinder.getSubClassBeans(AbstractDeviceOperate.class);
        if (beans.isEmpty()) throw new ServiceException("没有设备可以进行操作");

        var executor = Executors.newFixedThreadPool(Integer.min(beans.size(),MAX_ASYNC_PROCESSOR_NUM));

        // 并行执行所有匹配的操作
        List<CompletableFuture<Map.Entry<String, Map<String, Object>>>> futures = beans.entrySet().stream()
                .filter(e -> e.getValue().deviceName().equals(name))
                .map(e -> CompletableFuture.supplyAsync(() -> {
                    checkTheModuleIsRegistered(e.getValue());
                    return Map.entry(e.getValue().resultName(), e.getValue().operate(body));
                }, executor).exceptionally(ex ->
                        Map.entry(e.getValue().resultName(),
                                Map.of("msg", e.getKey() + " hasErr: " + ex.getMessage()))
                ))
                .toList();

        // 等待全部完成
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue,
                                (a, b) -> { a.putAll(b); return a; }, // 处理同名 resultName
                                ConcurrentHashMap::new
                        )))
                .thenApply(Success::new)
                .whenComplete((r, e) -> executor.shutdownNow());
    }




    /**
     * 检查设备在yml中是否注册。如果没有则会抛出顶级异常
     *
     * @param bean Extensions 包中的各个抽象类的派生类
     */
    public <T extends AbstractExtensionBase> void checkTheModuleIsRegistered(T bean) {
        if (!StringUtils.hasText(bean.deviceName()))
            throw new ServiceException(bean.getClass().getName() + "的 methodName不允许返回空或空字符");
        if (registersBeanConfig.getModules()
                .stream()
                .noneMatch(s -> s.getName().equals(bean.deviceName()) &&  StringUtils.hasText(s.getParentPackage()) &&
                        bean.getClass().getPackageName().contains(s.getParentPackage())))
            throw new ServiceException("不存在的设备 或者 设备没有代码实现");


    }

}
