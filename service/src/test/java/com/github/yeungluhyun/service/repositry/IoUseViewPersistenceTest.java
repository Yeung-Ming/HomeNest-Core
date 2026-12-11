package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.DeviceEntity;
import com.github.yeungluhyun.service.entity.PiIoEntity;
import com.github.yeungluhyun.service.entity.SerialEntity;
import com.github.yeungluhyun.service.entity.SerialIoUse;
import com.github.yeungluhyun.service.entity.SerialIoUseId;
import com.github.yeungluhyun.service.entity.SwitchEntity;
import com.github.yeungluhyun.service.entity.TriggerMethod;
import com.github.yeungluhyun.service.entity.IoUseView;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证不再依赖触发器时，SwitchEntity / SerialEntity 的实体关联能维护 io_use_view。
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = IoUseViewPersistenceTest.TestConfig.class)
class IoUseViewPersistenceTest {

    private static final Path DB_FILE = Path.of("target", "io-use-persist-test-" + UUID.randomUUID() + ".db");

    @Autowired
    SwitchRepository switchRepository;

    @Autowired
    SerialRepository serialRepository;

    @Autowired
    DeviceRepository deviceRepository;

    @Autowired
    EntityManager em;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + DB_FILE.toAbsolutePath());
        registry.add("spring.datasource.driver-class-name", () -> "org.sqlite.JDBC");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.community.dialect.SQLiteDialect");
        // SQLite 下让 id 成为 rowid 别名，测试改用显式 DDL
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("spring.sql.init.mode", () -> "never");
    }

    @BeforeEach
    void createSchema() {
        jdbcTemplate.execute((java.sql.Connection connection) -> {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource("io-persistence-schema.sql"));
            populator.populate(connection);
            return null;
        });
    }

    @Test
    void switchDoDiCascadeMaintainsIoUseView() {
        insertPiIo(11, 12, 13);

        SwitchEntity switchEntity = new SwitchEntity();
        switchEntity.setDoTriggerMethod(TriggerMethod.Low);
        switchEntity.setDiTriggerMethod(TriggerMethod.Low);
        switchEntity.setDoAddress(new PiIoEntity(11));
        switchEntity.setDiAddress(new PiIoEntity(13));

        Integer switchId = switchRepository.saveAndFlush(switchEntity).id;
        em.clear();

        assertThat(ioUseRows()).containsExactly(
                new Row(11, null),
                new Row(13, null));

        SwitchEntity managed = switchRepository.findById(switchId).orElseThrow();
        managed.setDoAddress(new PiIoEntity(12));
        switchRepository.saveAndFlush(managed);
        em.clear();

        assertThat(ioUseRows()).containsExactly(
                new Row(12, null),
                new Row(13, null));

        managed = switchRepository.findById(switchId).orElseThrow();
        managed.setDoAddress(null);
        switchRepository.saveAndFlush(managed);
        em.clear();

        assertThat(ioUseRows()).containsExactly(new Row(13, null));

        managed = switchRepository.findById(switchId).orElseThrow();
        managed.linkDevice(1L);
        switchRepository.saveAndFlush(managed);
        em.clear();

        assertThat(ioUseRows()).containsExactly(new Row(13, 1));
    }

    @Test
    void serialCascadeMaintainsPiIoListAndIoUseView() {
        insertPiIo(8);

        SerialEntity serial = new SerialEntity();
        serial.setComAddress("/dev/ttyS0");
        serial.setPiIoList(new HashSet<>());
        Integer serialId = serialRepository.saveAndFlush(serial).id;

        SerialIoUse link = new SerialIoUse();
        link.setId(new SerialIoUseId(serialId, 8));
        link.setSerial(serial);
        IoUseView ioUse = new IoUseView();
        ioUse.setIoId(8);
        ioUse.setDeviceId(2L);
        link.setIoUse(ioUse);
        serial.getPiIoList().add(link);

        serialRepository.saveAndFlush(serial);
        em.clear();

        assertThat(piIoListRows()).containsExactly(new Row(serialId, 8));
        assertThat(ioUseRows()).containsExactly(new Row(8, 2));

        SerialEntity managed = serialRepository.findById(serialId).orElseThrow();
        managed.getPiIoList().clear();
        serialRepository.saveAndFlush(managed);
        em.clear();

        assertThat(piIoListRows()).isEmpty();
        assertThat(ioUseRows()).isEmpty();
    }

    @Test
    void deviceFetchJoinInitializesSwitchAddresses() {
        insertPiIo(11, 13);

        SwitchEntity switchEntity = new SwitchEntity();
        switchEntity.setDoTriggerMethod(TriggerMethod.Low);
        switchEntity.setDiTriggerMethod(TriggerMethod.Low);
        switchEntity.setDoAddress(new PiIoEntity(11));
        switchEntity.setDiAddress(new PiIoEntity(13));
        switchEntity = switchRepository.saveAndFlush(switchEntity);

        DeviceEntity device = new DeviceEntity();
        device.setName("测试灯");
        device.setSwitchEntity(switchEntity);
        deviceRepository.saveAndFlush(device);
        em.clear();

        List<DeviceEntity> devices = deviceRepository.findAllWithDeleteFalseFetchSwitch();
        assertThat(devices).hasSize(1);
        DeviceEntity loaded = devices.get(0);
        assertThat(loaded.getSwitchEntity().getDoAddress().getAddress()).isEqualTo(11);
        assertThat(loaded.getSwitchEntity().getDiAddress().getAddress()).isEqualTo(13);
    }

    private void insertPiIo(long... ids) {
        for (long id : ids) {
            em.createNativeQuery("insert into pi_io(id, version, deleted, address, feature) "
                    + "values (" + id + ", 0, 0, " + id + ", 'DIDO')").executeUpdate();
        }
    }

    private List<Row> ioUseRows() {
        return rows("select io_id, device_id from io_use_view order by io_id");
    }

    private List<Row> piIoListRows() {
        return rows("select serial_device_id, io_id from pi_io_list order by io_id");
    }

    private List<Row> rows(String sql) {
        List<?> raw = em.createNativeQuery(sql).getResultList();
        List<Row> result = new ArrayList<>();
        for (Object item : raw) {
            Object[] values = (Object[]) item;
            Integer second = values[1] == null ? null : ((Number) values[1]).intValue();
            result.add(new Row(((Number) values[0]).intValue(), second));
        }
        return result;
    }

    private record Row(Integer first, Integer second) {
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EntityScan(basePackages = "com.github.yeungluhyun.service")
    @EnableJpaRepositories(basePackages = "com.github.yeungluhyun.service.repositry")
    static class TestConfig {
    }
}
