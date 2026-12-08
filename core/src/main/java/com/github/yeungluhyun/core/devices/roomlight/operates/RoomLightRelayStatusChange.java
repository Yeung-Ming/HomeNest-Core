package com.github.yeungluhyun.core.devices.roomlight.operates;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.extension.operate.AbstractDeviceOperate;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.github.yeungluhyun.core.devices.roomlight.details.RoomLightRelayStatus;
import com.github.yeungluhyun.core.devices.roomlight.enums.RoomLightEnum;
import com.github.yeungluhyun.core.devices.roomlight.registies.RoomLightIoRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间灯继电器状态改变
 */
@Component
public class RoomLightRelayStatusChange extends AbstractDeviceOperate {
    @Override
    public String deviceName() {
        return RoomLightEnum.DEVICE_NAME.getName();
    }

    @Override
    protected String methodName() {
        return RoomLightEnum.RELAY_METHOD.getName();
    }

    @SuppressWarnings("unchecked")
    @Override
    protected Map<String, Object> operate(List<AbstractGpioRegistry<?>> registries, Map<String, Object> operationParam) {

        if (!operationParam.containsKey(methodName()) || ((Map<String, Object>) operationParam.get(methodName()))
                .get(RoomLightRelayStatus.STATUS) == null) {
            throw new ServiceException("参数不正确");
        }
        var targetStatus = ((Map<String, Boolean>) operationParam.get(methodName())).get(RoomLightRelayStatus.STATUS);
        var result = new HashMap<String, Object>();

        var ioRegistry = findByType(registries, RoomLightIoRegistry.class);


        ioRegistry.ioOperate(output -> {
            if (targetStatus)
                output.high();
            else output.low();
            result.put(RoomLightRelayStatus.STATUS,targetStatus && output.isHigh());
        });

        return result;
    }
}
