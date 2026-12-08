package com.github.yeungluhyun.core.context.extension;

import com.github.yeungluhyun.core.context.AbstractClassSubClassFinder;
import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;

import java.util.List;

public abstract class AbstractExtensionBase {
    @Resource
    AbstractClassSubClassFinder abstractClassSubClassFinder;

    public abstract String deviceName();

    /**
     * 获取IO注册器
     *
     * @param deviceName 设备名称
     * @return 只属于该设备且代码在这个设备的包里面的 bean 键值对
     */
    @SuppressWarnings("unchecked")
    public final List<AbstractGpioRegistry<?>> getRegistries(String deviceName) {
        if (!StringUtils.hasText(deviceName)) throw new ServiceException("设备名称不允许为空");
        var beans =(List<AbstractGpioRegistry<?>>)(List<?>) abstractClassSubClassFinder.getSubClassBeansToList(AbstractGpioRegistry.class);
        if (beans.isEmpty()) throw new ServiceException("没有设备注册 IO");

        return beans.stream()
                .filter(s -> s.deviceName().equals(deviceName)).toList();

    }

    /**
     * 在beans列表当中查找注册器
     */
    public  <T extends AbstractGpioRegistry<?>> T findByType(
            List<AbstractGpioRegistry<?>> beans,
            Class<T> targetType) {
        return beans.stream()
                .filter(targetType::isInstance)
                .map(targetType::cast)  // 安全转型
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "找不到类型: " + targetType.getSimpleName()));
    }



}
