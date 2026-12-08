package com.github.yeungluhyun.core.devices.roomexhaustfan.tools;


import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.github.yeungluhyun.core.devices.roomexhaustfan.enums.CmdIndexes;

@SuppressWarnings("unused")
public class SiliconControlledCmd {
    private static final Object lock = new Object();
    public static final Integer CMD_NUM = 8;
    public static final byte[] GET_VOLTAGE_CMD = new byte[]{0x01, 0x03, 0x02};


    /**
     * 查询电压
     *
     * @return 带 CRC 的命令
     */
    public static byte[] getVoltageCmd() {
        return CrcTools.withCrc(new byte[]{(byte) 0x01, (byte) 0x03, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x01});
    }

    /**
     * 从串口回调中获取电压值
     * @param resp 串口回调
     * @return 10进制整型
     */
    public static int getVoltageFromResult(byte[] resp) {
        if (resp.length != CMD_NUM) throw new ServiceException("串口命令只有8个字节");

        var count = 0;
        for (int i = 0; i < GET_VOLTAGE_CMD.length; i++) {
            if (resp[i] == GET_VOLTAGE_CMD[i]) count++;
        }
        if (count != GET_VOLTAGE_CMD.length) {
            throw new ServiceException("返回的命令不是电压值反馈");
        }

        return resp[CmdIndexes.DATA_PLACEHOLDER] & 0xFF;
    }


    /**
     * 设置电压
     *
     * @param percentage 0% - 100%
     * @return 带 CRC 的命令
     */
    public static byte[] setVoltage(Integer percentage) {
        synchronized (lock) {
            return CrcTools.withCrc(new byte[]{(byte) 0x01, (byte) 0x06, (byte) 0x00, (byte) 0x01, (byte) ((percentage >> 8) & 0xFF), (byte) (percentage & 0xFF)});
        }
    }


}
