package com.cruise.activity.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "spring.flyway", name = "enabled", havingValue = "true")
class DiningFlywayConfig {

    @Bean
    FlywayMigrationStrategy diningMigrationStrategy() {
        return flyway -> {
            var configuration = flyway.getConfiguration();
            String[] schemas = configuration.getSchemas();
            String schema = configuration.getDefaultSchema();
            if (schema == null && schemas.length > 0) {
                schema = schemas[0];
            }
            if (configuration.isBaselineOnMigrate()
                    && diningTablesAlreadyExist(configuration.getDataSource(), schema)) {
                // Older releases created these tables through Hibernate without Flyway history.
                Flyway.configure(configuration.getClassLoader())
                        .configuration(configuration)
                        .baselineVersion("1")
                        .load()
                        .migrate();
            } else {
                flyway.migrate();
            }
        };
    }

    private boolean diningTablesAlreadyExist(DataSource dataSource, String schema) {
        Integer tableCount = new JdbcTemplate(dataSource).queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = coalesce(?, current_schema())
                  AND table_type = 'BASE TABLE'
                  AND table_name IN (
                    'dining_restaurants', 'dining_tables', 'dining_reservations', 'guest_dietary_profiles'
                  )
                """, Integer.class, schema);
        return Integer.valueOf(4).equals(tableCount);
    }
}
