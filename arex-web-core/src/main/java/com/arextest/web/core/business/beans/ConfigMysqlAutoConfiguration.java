package com.arextest.web.core.business.beans;

import com.arextest.config.repository.impl.ApplicationConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.ApplicationOperationConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.ApplicationServiceConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.DynamicClassConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.InstancesConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.ServiceCollectConfigurationRepositoryImpl;
import com.arextest.config.repository.impl.SystemConfigurationRepositoryImpl;
import com.arextest.web.core.repository.mysql.config.ApplicationConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.ApplicationOperationConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.ApplicationServiceConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.ConfigApplicationMapper;
import com.arextest.web.core.repository.mysql.config.ConfigDynamicClassMapper;
import com.arextest.web.core.repository.mysql.config.ConfigInstancesMapper;
import com.arextest.web.core.repository.mysql.config.ConfigRecordServiceMapper;
import com.arextest.web.core.repository.mysql.config.ConfigServiceMapper;
import com.arextest.web.core.repository.mysql.config.ConfigServiceOperationMapper;
import com.arextest.web.core.repository.mysql.config.ConfigSystemMapper;
import com.arextest.web.core.repository.mysql.config.DynamicClassConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.InstancesConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.ServiceCollectConfigurationMysqlRepository;
import com.arextest.web.core.repository.mysql.config.SystemConfigurationMysqlRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mysql-backed config repositories (application, service, operation, instances,
 * record-service collect, dynamic class, system config). Mirrors
 * {@link ConfigBeanAutoConfig} which registers the mongo editions for
 * arex.api.repository.type=mongodb. Beans are returned as the concrete
 * config-library *RepositoryImpl types so existing by-type injection points
 * keep working unchanged.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ConfigMysqlAutoConfiguration {

  @Bean
  public ApplicationConfigurationRepositoryImpl applicationConfigurationRepositoryImpl(
      ConfigApplicationMapper mapper) {
    return new ApplicationConfigurationMysqlRepository(mapper);
  }

  @Bean
  public ApplicationServiceConfigurationRepositoryImpl applicationServiceConfigurationRepositoryImpl(
      ConfigServiceMapper mapper,
      ApplicationOperationConfigurationRepositoryImpl operationConfigurationRepository) {
    return new ApplicationServiceConfigurationMysqlRepository(mapper,
        operationConfigurationRepository);
  }

  @Bean
  public ApplicationOperationConfigurationRepositoryImpl applicationOperationConfigurationRepositoryImpl(
      ConfigServiceOperationMapper mapper) {
    return new ApplicationOperationConfigurationMysqlRepository(mapper);
  }

  @Bean
  public InstancesConfigurationRepositoryImpl instancesConfigurationRepositoryImpl(
      ConfigInstancesMapper mapper) {
    return new InstancesConfigurationMysqlRepository(mapper);
  }

  @Bean
  public ServiceCollectConfigurationRepositoryImpl serviceCollectConfigurationRepositoryImpl(
      ConfigRecordServiceMapper mapper) {
    return new ServiceCollectConfigurationMysqlRepository(mapper);
  }

  @Bean
  public DynamicClassConfigurationRepositoryImpl dynamicClassConfigurationRepositoryImpl(
      ConfigDynamicClassMapper mapper) {
    return new DynamicClassConfigurationMysqlRepository(mapper);
  }

  @Bean
  public SystemConfigurationRepositoryImpl systemConfigurationRepository(
      ConfigSystemMapper mapper) {
    return new SystemConfigurationMysqlRepository(mapper);
  }
}
