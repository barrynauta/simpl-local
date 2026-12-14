package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import org.junit.jupiter.api.Test;

class SchedulingConfigTest {

    @Test
    void buildsJdbcTemplateLockProvider() {
        DataSource dataSource = mock(DataSource.class);
        LockProvider lockProvider = new SchedulingConfig().lockProvider(dataSource);
        assertThat(lockProvider).isInstanceOf(JdbcTemplateLockProvider.class);
    }
}
