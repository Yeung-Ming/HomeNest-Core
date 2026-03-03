package com.github.yeungluhyun.devices.toiletlight.details;

import com.github.yeungluhyun.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.context.extension.info.AbstractDeviceDetail;
import com.github.yeungluhyun.devices.toiletlight.enums.ToiletLightEnums;
import com.github.yeungluhyun.devices.toiletlight.registies.ToiletLightRelayIoRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 厕所灯继电器状态详情
 */
@Component
public class ToiletLightRelayStatusDetail extends AbstractDeviceDetail {
    @Override
    public String deviceName() {
        return ToiletLightEnums.DEVICE_NAME.getName();
    }

    @Override
    protected String methodName() {
        return ToiletLightEnums.DETAIL_DEFAULT_METHOD.getName();
    }

    @Override
    protected Map<String, Object> detail(List<AbstractGpioRegistry<?>> beans) {
        var gpio =findByType(beans, ToiletLightRelayIoRegistry.class);
        var result = new HashMap<String,Object>();
        gpio.ioOperate(output -> result.put("status",output.isHigh()));
        return result;
    }
}
