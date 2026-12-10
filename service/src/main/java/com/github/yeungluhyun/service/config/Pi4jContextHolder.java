package com.github.yeungluhyun.service.config;

import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import org.springframework.stereotype.Component;

/**
 * service 自给的 Pi4J {@link Context} 持有者。
 * <p>普通 {@code @Component}，非 {@code Context} 类型 {@code @Bean}，避免与 core 现有
 * {@code RaspberryPiContext.PiAutoContext()}（返回 null 的 Bean）产生同类型 Bean 歧义。</p>
 */
@Component
public class Pi4jContextHolder {

    private final Context context = Pi4J.newAutoContext();

    public Context context() {
        return context;
    }
}
