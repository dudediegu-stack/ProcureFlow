package com.dudediegu.procureflow;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 验证配置文件里的数据库连接参数真实可用。
 *
 * <p>HikariCP 连接池是懒初始化的：应用启动成功不代表数据库可连，
 * 必须有至少一次真实查询，"数据库可用"才算被证明。
 */
@SpringBootTest
@ActiveProfiles("local")
class DatabaseConnectivityTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldConnectToMySQL() {
        Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertEquals(1, one);
    }
}
