package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

class TransactionConfigTest {

    @Test
    void buildsJdbcTransactionManagerOverGivenDataSource() {
        DataSource dataSource = mock(DataSource.class);
        var manager = new TransactionConfig().transactionManager(dataSource);
        assertThat(manager).isInstanceOf(DataSourceTransactionManager.class);
        assertThat(((DataSourceTransactionManager) manager).getDataSource()).isSameAs(dataSource);
    }
}
