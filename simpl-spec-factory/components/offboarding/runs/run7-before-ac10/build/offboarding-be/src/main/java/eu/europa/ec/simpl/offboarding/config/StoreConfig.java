package eu.europa.ec.simpl.offboarding.config;

import com.zaxxer.hikari.HikariDataSource;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.store.JdbcAttempts;
import eu.europa.ec.simpl.offboarding.store.JdbcForcedRequests;
import eu.europa.ec.simpl.offboarding.store.JdbcLocks;
import eu.europa.ec.simpl.offboarding.store.JdbcOutbox;
import eu.europa.ec.simpl.offboarding.store.JdbcRetention;
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.support.TransactionTemplate;

/** The PostgreSQL store (E104): application role, retention role (D123), ShedLock for the jobs (D140). */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT10M")
public class StoreConfig {

    @Bean
    Stores.Attempts attempts(JdbcClient jdbc, TransactionTemplate tx) {
        return new JdbcAttempts(jdbc, tx);
    }

    @Bean
    Stores.Locks locks(JdbcClient jdbc) {
        return new JdbcLocks(jdbc);
    }

    @Bean
    Stores.ForcedRequests forcedRequests(JdbcClient jdbc, TransactionTemplate tx) {
        return new JdbcForcedRequests(jdbc, tx);
    }

    @Bean
    Stores.Outbox outbox(JdbcClient jdbc) {
        return new JdbcOutbox(jdbc);
    }

    @Bean
    Stores.Retention retention(
            @Value("${spring.datasource.url}") String url,
            @Value("${offboarding.db.retention-user}") String user,
            @Value("${offboarding.db.retention-password}") String password) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(url);
        ds.setUsername(user);
        ds.setPassword(password);
        ds.setMaximumPoolSize(1);
        ds.setMinimumIdle(0);
        ds.setPoolName("retention");
        ds.setInitializationFailTimeout(-1);
        return new JdbcRetention(JdbcClient.create(ds));
    }

    @Bean
    LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }
}
