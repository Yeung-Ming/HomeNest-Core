package com.github.yeungluhyun.core.devices.roomexhaustfan.tools;

public class CrcTools {

    public synchronized static int crc16Modbus(byte[] data) {
        int crc = 0xFFFF;

        for (byte b : data) {
            crc ^= (b & 0xFF);
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x0001) != 0) {
                    crc >>= 1;
                    crc ^= 0xA001;
                } else {
                    crc >>= 1;
                }
            }
        }
        return crc;
    }

    public synchronized static byte[] withCrc(byte[] data) {
        int crc = crc16Modbus(data);
        byte crcLow = (byte) (crc & 0xFF);        // 低字节
        byte crcHigh = (byte) ((crc >> 8) & 0xFF); // 高字节

        byte[] result = new byte[data.length + 2];
        System.arraycopy(data, 0, result, 0, data.length);
        result[data.length] = crcLow;
        result[data.length + 1] = crcHigh;
        return result;
    }
}
