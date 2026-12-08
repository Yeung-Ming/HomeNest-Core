package com.github.yeungluhyun.core.context.extension.info;

import com.github.yeungluhyun.core.context.extension.AbstractExtensionBase;
import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 设备详情抽象类
 */
public abstract class AbstractDeviceDetail extends AbstractExtensionBase {

    /**
     * 设备名称
     *
     * @return 返回设备名称。必须和yml中配置的name一样
     */
    @SuppressWarnings("unused")
    public abstract String deviceName();

    /**
     * 回调名称
     *
     * @return 执行代号
     */
    public String resultName() {
        var name = this.methodName();
        if (!StringUtils.hasText(name)) throw new ServiceException(this.getClass().getName() + "的执行名称不允许为空");
        return name;
    }

    /**
     * 执行代号(名称)
     *
     * @throws NullPointerException 如果返回值为空则会抛出空指针异常
     */
    protected abstract String methodName();

    /**
     * 设备详情
     *
     * @return 具体的信息
     */
    public final Map<String, Object> detail() {
        return detail(this.getRegistries(this.deviceName()));
    }

    @SuppressWarnings({"uncheckd"})
    protected abstract  Map<String, Object> detail( List< AbstractGpioRegistry<?>> beans);

}
