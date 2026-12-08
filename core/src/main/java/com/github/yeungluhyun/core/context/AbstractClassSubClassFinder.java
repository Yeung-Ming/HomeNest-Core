package com.github.yeungluhyun.core.context;

import jakarta.annotation.Resource;
import org.springframework.context.ApplicationContext;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class AbstractClassSubClassFinder {
    @Resource
    private ApplicationContext applicationContext;

    /**
     * 方法1：从Spring容器中获取Bean
     */
    @SuppressWarnings("unused")
    public <T> Map<String, T> getSubClassBeans(Class<T> abstractClass) {
        return applicationContext.getBeansOfType(abstractClass);
    }
    @SuppressWarnings("unused")
    public <T> List<T> getSubClassBeansToList(Class<T> abstractClass){
        var beanMap = this.getSubClassBeans(abstractClass);
       return beanMap.values().stream().toList();
    }


}
