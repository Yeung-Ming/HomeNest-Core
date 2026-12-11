package com.github.yeungluhyun.service.config;

import lombok.RequiredArgsConstructor;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class StartupManager implements SmartInitializingSingleton {

    private final List<StartUpTask> tasks;

    @Override
    public void afterSingletonsInstantiated() {
        tasks.stream()
                .sorted(Comparator.comparingInt(task -> {
                    Startup annotation = AopUtils.getTargetClass(task)
                            .getAnnotation(Startup.class);
                    return annotation.value();
                })).forEach(StartUpTask::execute);
    }
}