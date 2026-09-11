package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonEncryptionConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonEncryptionCollection;
import com.arextest.web.model.mapper.ConfigComparisonEncryptionMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonEncryptionConfigurationRepositoryImpl}.
 * Mirrors the mongo method set (no {@code queryById} override, so the interface
 * default is inherited exactly like the mongo bean).
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonEncryptionMysqlRepository
    implements ConfigRepositoryProvider<ComparisonEncryptionConfiguration> {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonEncryptionCollection,
      ComparisonEncryptionConfiguration> delegate;

  @Autowired
  public ComparisonEncryptionMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_encryption",
        ConfigComparisonEncryptionCollection.class,
        ConfigComparisonEncryptionMapper.INSTANCE::dtoFromDao,
        ConfigComparisonEncryptionMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getPath()),
        (dst, src) -> dst.setPath(src.getPath()));
  }

  @Override
  public List<ComparisonEncryptionConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonEncryptionConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonEncryptionConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonEncryptionConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonEncryptionConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonEncryptionConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonEncryptionConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonEncryptionConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }
}
