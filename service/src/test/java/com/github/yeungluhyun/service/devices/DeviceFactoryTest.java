package com.github.yeungluhyun.service.devices;

import java.util.List;

import com.github.yeungluhyun.service.devices.capability.PwmControllable;
import com.github.yeungluhyun.service.devices.capability.SpeedControllable;
import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.SwitchEntity;
import com.pi4j.context.Context;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class DeviceFactoryTest {

    private final Context context = mock(Context.class);
    private final DeviceFactory factory = new DeviceFactory(List.of(new SwitchDeviceCreator()));

    private static DeviceEntity switchDevice(long id, String name) {
        DeviceEntity entity = new DeviceEntity();
        entity.id = id;
        entity.setName(name);
        entity.setTypeCode(DeviceTypes.SWITCH);
        entity.setSwitchEntity(new SwitchEntity());
        return entity;
    }

    @Test
    void create_switch_returns_normal_device_with_abstract_static_type() {
        DeviceEntity entity = switchDevice(1L, "房间灯");

        AbstractDevice device = factory.create(DeviceTypes.SWITCH, entity, context);

        assertThat(device).isInstanceOf(NormalDevice.class);
        assertThat(device.deviceEntity.id).isEqualTo(1L);
    }

    @Test
    void create_unknown_code_throws_with_code_in_message() {
        DeviceEntity entity = switchDevice(1L, "房间灯");

        assertThatThrownBy(() -> factory.create("unknown", entity, context))
                .isInstanceOf(UnknownDeviceTypeException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void duplicate_type_registration_is_rejected_by_constructor() {
        DeviceCreator duplicate = new DeviceCreator() {
            @Override
            public String typeCode() {
                return DeviceTypes.SWITCH;
            }

            @Override
            public AbstractDevice create(DeviceEntity deviceEntity, Context context) {
                return new NormalDevice(deviceEntity, context);
            }
        };

        assertThatThrownBy(() -> new DeviceFactory(List.of(new SwitchDeviceCreator(), duplicate)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(DeviceTypes.SWITCH);
    }

    @Test
    void switch_device_of_other_type_without_bound_switch_fails_with_device_name() {
        DeviceEntity entity = switchDevice(2L, "未绑开关设备");
        entity.setSwitchEntity(null);

        assertThatThrownBy(() -> factory.create(DeviceTypes.SWITCH, entity, context))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("未绑开关设备");
    }

    @Test
    void unsupported_capability_is_detected_and_required_operation_fails() {
        AbstractDevice device = factory.create(DeviceTypes.SWITCH, switchDevice(3L, "房间灯"), context);

        assertThat(DeviceCapability.supports(device, SpeedControllable.class)).isFalse();
        assertThat(DeviceCapability.find(device, SpeedControllable.class)).isEmpty();
        assertThatThrownBy(() -> DeviceCapability.require(device, PwmControllable.class))
                .isInstanceOf(UnsupportedDeviceOperationException.class)
                .hasMessageContaining(PwmControllable.class.getSimpleName());
    }

    @Test
    void supports_reports_registered_code_only() {
        assertThat(factory.supports(DeviceTypes.SWITCH)).isTrue();
        assertThat(factory.supports("unknown")).isFalse();
    }
}
