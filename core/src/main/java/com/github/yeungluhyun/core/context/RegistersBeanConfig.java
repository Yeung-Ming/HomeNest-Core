package com.github.yeungluhyun.core.context;

import com.github.yeungluhyun.core.context.deviceTypeEnum.DeviceTypeEnum;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 注册器 Bean 配置
 */
@Component
@ConfigurationProperties(prefix = "registers")
@Data
public class RegistersBeanConfig {

    private List<Module> modules;


    @Data
    public static class Module{

        /**
         * 用电器名称
         */
        private String name;
        /**
         * 所处软件包
         */
        private String parentPackage;

        /**
         * 图标
         */
        private String icon;


        private DeviceTypeEnum deviceType;
    }

}
