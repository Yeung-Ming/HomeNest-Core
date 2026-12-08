package com.github.yeungluhyun.core.context;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RaspberryPiContext {

    @Resource
    RegistersBeanConfig registersBeanConfig;

    @Resource
    AbstractClassSubClassFinder abstractClassSubClassFinder;

    @Bean
    public Context PiAutoContext() {
//        var context = Pi4J.newAutoContext();
//        invokeTheAllRegisters(context);
//        return context;
        return null;
    }


    private void invokeTheAllRegisters(Context context) {
        var beans = abstractClassSubClassFinder.getSubClassBeansToList(AbstractGpioRegistry.class);

        beans.forEach((bean) -> {
            // 1. 看yml中有没有配置，如果没有配置就直接跳过这个bean的GPIO注册
            var configuration = registersBeanConfig.getModules().stream()
                    .anyMatch(s -> (bean.getClass().getPackageName().contains(s.getParentPackage())));
            if (!configuration) return;

            // 2. 去调用GPIO注册
            bean.registry(context);
        });
    }


}
