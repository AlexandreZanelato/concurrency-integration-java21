package br.com.zanelato.concurrency.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

public class DataSourceFactory {

    public static DataSource createH2InMemory() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:bench;DB_CLOSE_DELAY=-1");
        config.setUsername("sa");
        config.setPassword("");

        int maxPool = Integer.getInteger("HIKARI_MAX_POLL", 100);

        config.setMaximumPoolSize(Math.max(10, maxPool));
        config.setPoolName("HikariBench");
        config.setAutoCommit(true);

        return new HikariDataSource(config);
    }

}
