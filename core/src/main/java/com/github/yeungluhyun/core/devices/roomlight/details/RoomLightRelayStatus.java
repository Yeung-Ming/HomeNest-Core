package com.github.yeungluhyun.core.devices.roomlight.details;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.extension.info.AbstractDeviceDetail;
import com.github.yeungluhyun.core.devices.roomlight.enums.RoomLightEnum;
import com.github.yeungluhyun.core.devices.roomlight.registies.RoomLightIoRegistry;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间灯继电器状态
 */
@Component
public class RoomLightRelayStatus extends AbstractDeviceDetail {

    public static final String STATUS = "status";

    @Override
    public String deviceName() {
        return RoomLightEnum.DEVICE_NAME.getName();
    }

    @Override
    protected String methodName() {
        return RoomLightEnum.RELAY_METHOD.getName();
    }

    @Override
    protected Map<String, Object> detail(List<AbstractGpioRegistry<?>> beans) {
       var ioRegistry = findByType(beans, RoomLightIoRegistry.class);
       var result = new HashMap<String,Object>();
       ioRegistry.ioOperate(output -> result.put(STATUS,output.isHigh()));
       return result;
    }
}
