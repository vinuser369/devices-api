package com.vinu.devices;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DevicesApiApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void startsAndCreatesTheDevicesTable() {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.devices') IS NOT NULL", Boolean.class);

        assertThat(exists).isTrue();
    }
}
