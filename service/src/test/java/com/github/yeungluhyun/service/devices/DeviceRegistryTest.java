package com.github.yeungluhyun.service.devices;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.SwitchEntity;
import com.pi4j.context.Context;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DeviceRegistryTest {

    private final Context context = mock(Context.class);

    private static DeviceEntity switchDevice(long id) {
        DeviceEntity entity = new DeviceEntity();
        entity.id = id;
        entity.setName("设备" + id);
        entity.setTypeCode(DeviceTypes.SWITCH);
        entity.setSwitchEntity(new SwitchEntity());
        return entity;
    }

    @Test
    void same_device_id_returns_same_instance() {
        DeviceRegistry registry = new DeviceRegistry(
                new DeviceFactory(List.of(new SwitchDeviceCreator())), context);
        DeviceEntity entity = switchDevice(1L);

        AbstractDevice first = registry.get(entity);
        AbstractDevice second = registry.get(entity);

        assertThat(first).isSameAs(second);
    }

    @Test
    void evict_closes_old_instance_and_next_get_rebuilds() {
        CountingCreator creator = new CountingCreator();
        DeviceRegistry registry = new DeviceRegistry(new DeviceFactory(List.of(creator)), context);
        DeviceEntity entity = switchDevice(2L);

        AbstractDevice old = registry.get(entity);
        registry.evict(2L);
        AbstractDevice rebuilt = registry.get(entity);

        assertThat(rebuilt).isNotSameAs(old);
        assertThat(((CloseTrackingDevice) old).closed).isTrue();
        assertThat(creator.created.get()).isEqualTo(2);
    }

    @Test
    void registry_get_by_id_returns_cached_instance_only() {
        DeviceRegistry registry = new DeviceRegistry(
                new DeviceFactory(List.of(new SwitchDeviceCreator())), context);
        DeviceEntity entity = switchDevice(3L);

        assertThat(registry.get(3L)).isNull();
        AbstractDevice device = registry.get(entity);
        assertThat(registry.get(3L)).isSameAs(device);
    }

    @Test
    void concurrent_get_creates_instance_once() throws Exception {
        CountingCreator creator = new CountingCreator();
        DeviceRegistry registry = new DeviceRegistry(new DeviceFactory(List.of(creator)), context);
        DeviceEntity entity = switchDevice(4L);

        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        List<AbstractDevice> results = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    synchronized (results) {
                        results.add(registry.get(entity));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(10, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();

        assertThat(creator.created.get()).isEqualTo(1);
        assertThat(results).hasSize(threads).allMatch(d -> d == results.get(0));
    }

    /** 计数 + 返回可跟踪 close 的设备。 */
    private static final class CountingCreator implements DeviceCreator {
        final AtomicInteger created = new AtomicInteger();

        @Override
        public String typeCode() {
            return DeviceTypes.SWITCH;
        }

        @Override
        public AbstractDevice create(DeviceEntity deviceEntity, Context context) {
            created.incrementAndGet();
            return new CloseTrackingDevice(deviceEntity, context);
        }
    }

    private static final class CloseTrackingDevice extends NormalDevice {
        final AtomicBoolean closed = new AtomicBoolean();

        CloseTrackingDevice(DeviceEntity deviceEntity, Context context) {
            super(deviceEntity, context);
        }

        @Override
        public void close() {
            closed.set(true);
            super.close();
        }
    }
}
