package com.arextest.web.api.service.beans;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relational (mysql) wiring, active when arex.api.repository.type=mysql (the
 * default). DataSourceAutoConfiguration is excluded application-wide (the mongo
 * backend must not require a database), so the mysql backend builds its own
 * pool. MybatisAutoConfiguration still applies: it activates on the presence of
 * this single DataSource bean and creates the SqlSessionFactory for the mappers
 * under com.arextest.web.core.repository.mysql. Mirrors the storage / schedule
 * mysql configuration.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
@MapperScan("com.arextest.web.core.repository.mysql")
public class MysqlApiConfiguration {

  @Bean
  public DataSource apiMysqlDataSource(
      @Value("${spring.datasource.url}") String url,
      @Value("${spring.datasource.username}") String username,
      @Value("${spring.datasource.password}") String password,
      @Value("${spring.datasource.driver-class-name}") String driverClassName) {
    HikariDataSource dataSource = new HikariDataSource();
    dataSource.setJdbcUrl(url);
    dataSource.setUsername(username);
    dataSource.setPassword(password);
    dataSource.setDriverClassName(driverClassName);
    // report rows actually changed, aligning update counts with mongo's
    // getModifiedCount() semantics used by the repository > 0 checks
    dataSource.addDataSourceProperty("useAffectedRows", "true");
    return dataSource;
  }
}
