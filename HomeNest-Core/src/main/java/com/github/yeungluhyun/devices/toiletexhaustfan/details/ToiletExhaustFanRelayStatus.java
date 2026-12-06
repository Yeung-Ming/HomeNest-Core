package com.github.yeungluhyun.devices.toiletexhaustfan.details;

import com.github.yeungluhyun.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.context.extension.info.AbstractDeviceDetail;
import com.github.yeungluhyun.devices.toiletexhaustfan.enums.ToiletExhaustFanEnum;
import com.github.yeungluhyun.devices.toiletexhaustfan.registries.ToiletExhaustFanGpioRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ToiletExhaustFanRelayStatus extends AbstractDeviceDetail {
    @Override
    public String deviceName() {
        return ToiletExhaustFanEnum.DEVICE_NAME.getName();
    }

    @Override
    protected String methodName() {
        return ToiletExhaustFanEnum.DEFAULT_METHOD_NAME.getName();
    }

    @Override
    protected Map<String, Object> detail(List<AbstractGpioRegistry<?>> beans) {
        var gpio =findByType(beans, ToiletExhaustFanGpioRegistry.class);
        var result = new HashMap<String,Object>();
        gpio.ioOperate(output -> result.put("status",output.isHigh()));
        return result;
    }
}
