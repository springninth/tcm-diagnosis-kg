package org.blsys.zyzstp.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseBootstrapService {

    private final DataSource dataSource;

    @Value("${app.database-bootstrap.scripts:db/init.sql,db/rbac_init.sql}")
    private List<String> scripts;

    @PostConstruct
    public void initializeDatabase() {
        for (String script : scripts) {
            runScript(script);
        }
    }

    private void runScript(String path) {
        try (Connection connection = dataSource.getConnection()) {
            EncodedResource resource = new EncodedResource(new ClassPathResource(path), StandardCharsets.UTF_8);
            ScriptUtils.executeSqlScript(connection, resource);
            log.info("Database bootstrap script executed: {}", path);
        } catch (Exception e) {
            log.warn("Database bootstrap script skipped: {} - {}", path, e.getMessage());
        }
    }
}
