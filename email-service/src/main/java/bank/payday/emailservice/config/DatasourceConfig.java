package bank.payday.emailservice.config;

import org.springframework.beans.factory.annotation.Qualifier;   // <-- EKLENDİ
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
@EnableConfigurationProperties({AuthDsProperties.class, TxDsProperties.class})
public class DatasourceConfig {

    @Bean("authDs")
    public DataSource authDs(AuthDsProperties props) {
        return DataSourceBuilder.create()
                .url(props.getJdbcUrl())
                .username(props.getUsername())
                .password(props.getPassword())
                .driverClassName(props.getDriverClassName())
                .build();
    }

    @Bean("txDs")
    public DataSource txDs(TxDsProperties props) {
        return DataSourceBuilder.create()
                .url(props.getJdbcUrl())
                .username(props.getUsername())
                .password(props.getPassword())
                .driverClassName(props.getDriverClassName())
                .build();
    }

    @Bean("authJdbc")
    public JdbcTemplate authJdbc(@Qualifier("authDs") DataSource ds) {
        return new JdbcTemplate(ds);
    }

    @Bean("txJdbc")
    public JdbcTemplate txJdbc(@Qualifier("txDs") DataSource ds) {
        return new JdbcTemplate(ds);
    }
}