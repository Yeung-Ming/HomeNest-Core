package com.github.yeungluhyun.core.devices.roomexhaustfan.registries;

import com.github.yeungluhyun.core.context.extension.gpioregestry.AbstractGpioRegistry;
import com.github.yeungluhyun.core.context.throwable.ServiceException;
import com.pi4j.common.Metadata;
import com.pi4j.context.Context;
import com.pi4j.exception.InitializeException;
import com.pi4j.exception.ShutdownException;
import com.pi4j.io.IO;
import com.pi4j.io.serial.*;


import lombok.Getter;
import lombok.Synchronized;
import org.springframework.stereotype.Component;


/**
 * 房间换气扇 串口 IO 注册
 * <p>
 * 房间换气扇使用RS232可控硅控制。故注册 TX RX 为serial端口
 */
@Component
public class RoomExhaustFanSerialIoRegistry extends AbstractGpioRegistry<RoomExhaustFanSerialIoRegistry.SerialExtension> {


    public static final String IO_NAME = "/dev/ttyAMA0";

    public static final String IO_PROVIDER = "pigpio-serial";

    @Override
    public String deviceName() {
        return "房间换气扇";
    }

    @Override
    protected SerialExtension gpioRegistry(Context context) throws RuntimeException {
        var io = context.create(Serial.newConfigBuilder(context)
                .use_9600_N81()
                .dataBits_8()
                .parity(Parity.NONE)
                .stopBits(StopBits._1)
                .flowControl(FlowControl.NONE)
                .id("my-serial")
                .device(IO_NAME)
                .provider(IO_PROVIDER)
                .build());
        io.open();
        if (!io.isOpen()) {
            // log.err 开启串口失败
            return null;
        }

        return new SerialExtension(io);
    }


    public static class SerialExtension implements IO<Serial, SerialConfig, SerialProvider> {

        private final Serial serial;

        public SerialExtension(Serial serial) {
            this.serial = serial;
        }

        /**
         * 发送数据包给串口
         *
         * @param packet 数据包类
         * @return 数据包对象，内有串口返回
         */
        @Synchronized
        @SuppressWarnings("unused")
        public SerialPacket sendRequest(final SerialPacket packet, long timeout) {
            if (timeout == 0) throw new ServiceException("必须设置超时时间");
            serial.write(packet.getCommand());
            var beginTime = System.currentTimeMillis();
            while (true) {
                serial.read(packet.getResponse());
                var zeroCount = 0;
                for (byte b : packet.getResponse()) {
                    if (b == 0) zeroCount++;
                }
                if (zeroCount != packet.getResponse().length || System.currentTimeMillis() - beginTime >= timeout) {
                    System.gc();
                    return packet;
                }
            }

        }

        public  SerialPacket sendRequest(final SerialPacket packet) {
            return sendRequest(packet,200L);
        }

        @Override
        public SerialConfig config() {
            return serial.config();
        }

        @Override
        public Serial name(String s) {
            serial.name(s);
            return this.serial;
        }

        @Override
        public Serial description(String s) {
            serial.description(s);
            return this.serial;
        }

        @Override
        public SerialProvider provider() {
            return serial.provider();
        }

        @Override
        public String id() {
            return serial.id();
        }

        @Override
        public String name() {
            return serial.name();
        }

        @Override
        public String description() {
            return serial.description();
        }

        @Override
        public Metadata metadata() {
            return serial.metadata();
        }

        @Override
        public Object initialize(Context context) throws InitializeException {
            return serial.initialize(context);
        }

        @Override
        public Object shutdown(Context context) throws ShutdownException {
            return this.serial.shutdown(context);
        }
    }

    @Getter
    public static class SerialPacket {

        private final byte[] command;

        private final Thread invokeThread = Thread.currentThread();

        private final String description;

        private final byte[] response = new byte[8];

        public SerialPacket(String description, byte[] command) {
            this.description = description;
            this.command = command;
        }


    }

}
