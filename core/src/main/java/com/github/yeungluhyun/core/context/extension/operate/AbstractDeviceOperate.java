package com.github.yeungluhyun.core.context.extension.operate;

import com.github.yeungluhyun.core.context.AbstractClassSubClassFinder;
import com.github.yeungluhyun.core.context.extension.AbstractExtensionBase;
import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.throwable.ServiceException;

import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 设备操作抽象类
 */
@SuppressWarnings({"unused"})
public abstract class AbstractDeviceOperate extends AbstractExtensionBase {

    @Resource
    AbstractClassSubClassFinder abstractClassSubClassFinder;

    @SuppressWarnings("unused")
    public abstract String deviceName();

    @SuppressWarnings("unused")
    public String resultName() {
        var name = methodName();
        if (!StringUtils.hasText(name))
            throw new ServiceException(this.getClass().getName() + "的 methodName方法不允许返回空");
        return name;
    }


    protected abstract String methodName();

    @SuppressWarnings("unused")
    public Map<String, Object> operate(Map<String, Object> operationParam) {

        return operate(this.getRegistries(deviceName()), operationParam);

    }

    protected abstract Map<String, Object> operate(final List<AbstractGpioRegistry<?>> registries, final Map<String, Object> operationParam);
}
