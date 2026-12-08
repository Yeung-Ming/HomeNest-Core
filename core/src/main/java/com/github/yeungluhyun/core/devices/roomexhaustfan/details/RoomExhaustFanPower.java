package com.github.yeungluhyun.core.devices.roomexhaustfan.details;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.extension.info.AbstractDeviceDetail;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.DetailResponseKey;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.RoomExhaustFanEnums;
import com.github.yeungluhyun.core.devices.roomexhaustfan.registries.RoomExhaustFanGpioRegistry;
import com.github.yeungluhyun.core.devices.roomexhaustfan.registries.RoomExhaustFanSerialIoRegistry;
import com.github.yeungluhyun.core.devices.roomexhaustfan.tools.SiliconControlledCmd;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间换气扇电压
 */
@Component
@Slf4j
public class RoomExhaustFanPower extends AbstractDeviceDetail {


    private static final String METHOD_NAME = "power";

    @Override
    public String deviceName() {
        return RoomExhaustFanEnums.DEVICE.getName();
    }

    @Override
    protected String methodName() {
        return METHOD_NAME;
    }

    @Override
    protected Map<String, Object> detail(List<AbstractGpioRegistry<?>> beans) {

        var result = new HashMap<String, Object>();

        var digitalOutput = findByType(beans, RoomExhaustFanGpioRegistry.class);
        var serial = findByType(beans, RoomExhaustFanSerialIoRegistry.class);
        digitalOutput.ioOperate(output -> {

            if (output.isHigh()) {
                if (serial == null) throw new ServiceException("IO 注册器不存在或者IO注册器类名编写错误");
                serial.ioOperate(serialIo -> {
                    RoomExhaustFanSerialIoRegistry.SerialPacket resp;
                    var voltage = 0;
                    while (true) {
                        try {
                            resp = serialIo.sendRequest(new RoomExhaustFanSerialIoRegistry.SerialPacket("查询电压", SiliconControlledCmd.getVoltageCmd()), 1000);
                            voltage = SiliconControlledCmd.getVoltageFromResult(resp.getResponse());
                            break;
                        } catch (ServiceException ignored) {
                        }
                    }
                    log.info("查询电压回调" + Arrays.toString(resp.getResponse()));
                    log.info("电压值:" + voltage);
                    result.put(DetailResponseKey.VOLTAGE_PERCENTAGE.getKey(), voltage);
                });

            } else {
                result.put(DetailResponseKey.VOLTAGE_PERCENTAGE.getKey(), 0);
            }
        });
        return result;
    }
 

}
