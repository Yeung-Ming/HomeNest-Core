package com.github.yeungluhyun.devices.toiletexhaustfan.operates;

import com.github.yeungluhyun.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.context.extension.operate.AbstractDeviceOperate;
import com.github.yeungluhyun.devices.toiletexhaustfan.enums.ToiletExhaustFanEnum;
import com.github.yeungluhyun.devices.toiletexhaustfan.registries.ToiletExhaustFanGpioRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ToiletExhaustFanRelayChange extends AbstractDeviceOperate {

    public static final String STATUS = "status";

    @Override
    public String deviceName() {
        return ToiletExhaustFanEnum.DEVICE_NAME.getName();
    }

    @Override
    protected String methodName() {
        return ToiletExhaustFanEnum.DEFAULT_METHOD_NAME.getName();
    }

    @SuppressWarnings("unchecked")
    @Override
    protected Map<String, Object> operate(List<AbstractGpioRegistry<?>> registries, Map<String, Object> operationParam) {
        if (operationParam.isEmpty() || !operationParam.containsKey(methodName()) ||
                !((Map<String, Object>) operationParam.get(methodName())).containsKey(STATUS)) {
            throw new RuntimeException("请求参数不正确");
        }
        var targetStatus = ((Map<String, Boolean>) operationParam.get(methodName())).get(STATUS);
        var result = new HashMap<String,Object>();
        var io = findByType(registries, ToiletExhaustFanGpioRegistry.class);
        io.ioOperate(output ->{
            if(targetStatus) output.high();
            else output.low();
            result.put(STATUS,targetStatus && output.isHigh());
        });
        return result;
    }
}
