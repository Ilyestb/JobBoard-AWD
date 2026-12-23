package com.awd.monolith.common.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component
public class JobBoardSchemaHealthIndicator implements HealthIndicator {

    private static final Set<String> REQUIRED_TABLES =
            Set.of("address", "application", "candidate", "category", "job");

    private final DataSource dataSource;

    public JobBoardSchemaHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection();
             ResultSet tables = connection.getMetaData()
                     .getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            Set<String> existingTables = new TreeSet<>();
            while (tables.next()) {
                existingTables.add(tables.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }

            Set<String> missingTables = REQUIRED_TABLES.stream()
                    .filter(table -> !existingTables.contains(table))
                    .collect(Collectors.toCollection(TreeSet::new));
            if (!missingTables.isEmpty()) {
                return Health.down()
                        .withDetail("missingTables", missingTables)
                        .build();
            }

            return Health.up()
                    .withDetail("requiredTables", REQUIRED_TABLES)
                    .build();
        } catch (SQLException exception) {
            return Health.down(exception).build();
        }
    }
}
