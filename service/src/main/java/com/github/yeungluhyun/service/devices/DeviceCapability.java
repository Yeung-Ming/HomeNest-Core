package com.github.yeungluhyun.service.devices;

import java.util.Optional;

/**
 * 唯一的能力探测与强转点。整工程除本类外不应再出现针对设备类型的 {@code instanceof}/{@code cast}。
 */
public final class DeviceCapability {

    private DeviceCapability() {
    }

    /**
     * 能力探测：用于数据驱动 UI / 防御式判断。
     */
    public static boolean supports(AbstractDevice device, Class<?> capability) {
        return capability.isInstance(device);
    }

    /**
     * 探测并取值：有则给 Optional，无则空。
     */
    public static <T> Optional<T> find(AbstractDevice device, Class<T> capability) {
        return capability.isInstance(device)
                ? Optional.of(capability.cast(device))
                : Optional.empty();
    }

    /**
     * 强求：不支持则统一抛异常。整工程唯一强转点。
     */
    public static <T> T require(AbstractDevice device, Class<T> capability) {
        if (!capability.isInstance(device))
            throw new UnsupportedDeviceOperationException(device.deviceEntity.id, capability.getSimpleName());
        return capability.cast(device);
    }
}
