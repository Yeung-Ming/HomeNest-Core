package com.github.yeungluhyun.service.repositry;

import com.github.yeungluhyun.service.entity.IOFeature;
import com.github.yeungluhyun.service.views.IoResultView;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = PiIORepositoryJpqlTest.TestConfig.class)
class PiIORepositoryJpqlTest {

    private static final Path DB_FILE = Path.of("target", "io-repo-test-" + UUID.randomUUID() + ".db");

    @Autowired
    PiIORepository repository;

    @Autowired
    EntityManager em;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + DB_FILE.toAbsolutePath());
        registry.add("spring.datasource.driver-class-name", () -> "org.sqlite.JDBC");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.community.dialect.SQLiteDialect");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.sql.init.mode", () -> "never");
    }

    @Test
    void findAllWithUsedJoinsIoUseView() {
        // SQLite + Hibernate 下必须显式给 id
        em.createNativeQuery("insert into pi_io(id, version, deleted, address, feature) values (1, 0, 0, 1, 'DIDO')").executeUpdate();
        em.createNativeQuery("insert into pi_io(id, version, deleted, address, feature) values (2, 0, 0, 2, 'DIDO')").executeUpdate();
        em.createNativeQuery("insert into io_use_view(io_id, device_id) values (2, null)").executeUpdate();
        em.createNativeQuery("update pi_io set driver_board = 'A' where id = 2").executeUpdate();
        em.flush();
        em.clear();

        List<IoResultView> all = repository.findAllWithUsed(null);
        assertThat(all).hasSize(2);

        IoResultView first = all.stream().filter(view -> view.getId() == 1L).findFirst().orElseThrow();
        IoResultView second = all.stream().filter(view -> view.getId() == 2L).findFirst().orElseThrow();

        assertThat(first.isUsed()).isFalse();
        assertThat(second.isUsed()).isTrue();
        assertThat(second.getAddress()).isEqualTo(2);
        assertThat(second.getFeature()).isEqualTo(IOFeature.DIDO);
        assertThat(second.getDriverBoard()).isEqualTo("A");

        List<IoResultView> filtered = repository.findAllWithUsed("A");
        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).getId()).isEqualTo(2L);
        assertThat(filtered.get(0).isUsed()).isTrue();
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EntityScan(basePackages = "com.github.yeungluhyun.service")
    @EnableJpaRepositories(basePackages = "com.github.yeungluhyun.service.repositry")
    static class TestConfig {
    }
}
