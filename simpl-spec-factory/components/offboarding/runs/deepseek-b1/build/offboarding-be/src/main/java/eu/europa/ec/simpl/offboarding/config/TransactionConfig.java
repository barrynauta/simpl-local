package eu.europa.ec.simpl.offboarding.config;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * A JDBC transaction manager so that the append-only attempt writes and their outbox writes are
 * atomic. It replaces the JPA transaction manager (there are no entities), so {@link
 * org.springframework.transaction.annotation.Transactional} on the store works with JdbcTemplate.
 */
@Configuration
public class TransactionConfig {

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
