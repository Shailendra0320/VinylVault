package com.musicinsights.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Normalizes Railway/Render URI-style DB URLs ({@code mysql://}, {@code postgres://}) into JDBC form.
 */
@Configuration
@Profile({"mysql", "postgres"})
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(
            Environment environment,
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username:}") String username,
            @Value("${spring.datasource.password:}") String password
    ) {
        boolean mysql = Arrays.asList(environment.getActiveProfiles()).contains("mysql");
        ParsedJdbc parsed = parse(url, username, password, mysql);
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(parsed.jdbcUrl());
        ds.setDriverClassName(mysql ? "com.mysql.cj.jdbc.Driver" : "org.postgresql.Driver");
        if (StringUtils.hasText(parsed.username())) {
            ds.setUsername(parsed.username());
        }
        if (parsed.password() != null) {
            ds.setPassword(parsed.password());
        }
        return ds;
    }

    static ParsedJdbc parse(String url, String username, String password, boolean mysqlDefault) {
        String normalized = url == null ? "" : url.trim();
        String user = username;
        String pass = password;

        if (normalized.startsWith("mysql://") || normalized.startsWith("mysql2://")) {
            String scheme = normalized.startsWith("mysql2://") ? "mysql2://" : "mysql://";
            URI uri = URI.create(normalized);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 3306;
            String path = uri.getPath() == null ? "" : uri.getPath();
            String query = uri.getQuery();
            String jdbc = "jdbc:mysql://" + host + ":" + port + path;
            if (query != null && !query.isBlank()) {
                jdbc += "?" + query;
            } else {
                jdbc += "?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            }
            if (uri.getUserInfo() != null) {
                String info = uri.getUserInfo();
                int colon = info.indexOf(':');
                if (colon >= 0) {
                    if (!StringUtils.hasText(user)) {
                        user = decode(info.substring(0, colon));
                    }
                    if (pass == null || pass.isEmpty()) {
                        pass = decode(info.substring(colon + 1));
                    }
                } else if (!StringUtils.hasText(user)) {
                    user = decode(info);
                }
            }
            return new ParsedJdbc(jdbc, user, pass);
        }

        if (normalized.startsWith("postgres://") || normalized.startsWith("postgresql://")) {
            URI uri = URI.create(normalized);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath() == null ? "" : uri.getPath();
            String query = uri.getQuery();
            String jdbc = "jdbc:postgresql://" + host + ":" + port + path;
            if (query != null && !query.isBlank()) {
                jdbc += "?" + query;
            } else {
                jdbc += "?sslmode=require";
            }
            if (uri.getUserInfo() != null && uri.getUserInfo().contains(":")) {
                String[] parts = uri.getUserInfo().split(":", 2);
                if (!StringUtils.hasText(user)) {
                    user = parts[0];
                }
                if (pass == null || pass.isEmpty()) {
                    pass = parts[1];
                }
            }
            return new ParsedJdbc(jdbc, user, pass);
        }

        // Already JDBC — keep as-is
        if (mysqlDefault && normalized.startsWith("jdbc:postgresql://")) {
            // misconfigured; leave for Spring to fail loudly
        }
        return new ParsedJdbc(normalized, user, pass);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    record ParsedJdbc(String jdbcUrl, String username, String password) {}
}
