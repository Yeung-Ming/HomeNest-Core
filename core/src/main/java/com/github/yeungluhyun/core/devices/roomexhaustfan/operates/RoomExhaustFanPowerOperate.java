package com.github.yeungluhyun.core.devices.roomexhaustfan.operates;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.extension.operate.AbstractDeviceOperate;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.CmdIndexes;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.DetailResponseKey;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.RoomExhaustFanEnums;
import com.github.yeungluhyun.core.devices.roomexhaustfan.registries.RoomExhaustFanGpioRegistry;
import com.github.yeungluhyun.core.devices.roomexhaustfan.registries.RoomExhaustFanSerialIoRegistry;
import com.github.yeungluhyun.core.devices.roomexhaustfan.tools.SiliconControlledCmd;
import com.pi4j.io.gpio.digital.DigitalOutput;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间换气扇电力操作
 */
@Component
public class RoomExhaustFanPowerOperate extends AbstractDeviceOperate {
    public static final String METHOD_NAME = "power";
    public static final String VOLTAGE_PARAM = DetailResponseKey.VOLTAGE_PERCENTAGE.getKey();

    @Override
    public String deviceName() {
        return RoomExhaustFanEnums.DEVICE.getName();
    }

    @Override
    protected String methodName() {
        return METHOD_NAME;
    }

    @Override
    protected Map<String, Object> operate(final List<AbstractGpioRegistry<?>> registries, final Map<String, Object> operationParam) {
        //noinspection unchecked
        if (operationParam.isEmpty() || !operationParam.containsKey(METHOD_NAME)|| ((Map<String, Integer>) operationParam.get(METHOD_NAME)).get(VOLTAGE_PARAM) == null)
            throw new ServiceException("操作参数为空");

        //获取目标电压比例

        @SuppressWarnings("unchecked") var targetVoltage = ((Map<String, Integer>) operationParam.get(METHOD_NAME)).get(VOLTAGE_PARAM);

        var result = new HashMap<String,Object>();

        var serial = findByType(registries, RoomExhaustFanSerialIoRegistry.class);
        var powerIo = findByType(registries, RoomExhaustFanGpioRegistry.class);
        serial.ioOperate(serialIo -> {
            if (targetVoltage <= 0) powerIo.ioOperate(DigitalOutput::low);
            else {
                powerIo.ioOperate(DigitalOutput::high);

                while(true){
                    var resp = serialIo.sendRequest(new RoomExhaustFanSerialIoRegistry.SerialPacket("设置电压", SiliconControlledCmd.setVoltage(targetVoltage)));
                    if(resp.getResponse()[CmdIndexes.DATA_DATA] == (targetVoltage &0xFF)) {
                        result.put(DetailResponseKey.VOLTAGE_PERCENTAGE.getKey(),resp.getResponse()[CmdIndexes.DATA_DATA]& 0xFF);
                        break;
                    }

                }
            }
        });

        return result;
    }
}
