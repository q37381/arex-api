package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonIgnoreCategoryConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonIgnoreCategoryCollection;
import com.arextest.web.model.mapper.ConfigComparisonIgnoreCategoryMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonIgnoreCategoryConfigurationRepositoryImpl}.
 * Mirrors the mongo method set (only the 5 abstract methods plus the two
 * {@code listBy} / {@code queryByInterfaceIdAndOperationId} overrides; the
 * {@code insertList} / {@code removeByAppId} / {@code queryById} interface
 * defaults are inherited exactly like the mongo bean).
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonIgnoreCategoryMysqlRepository
    implements ConfigRepositoryProvider<ComparisonIgnoreCategoryConfiguration> {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonIgnoreCategoryCollection,
      ComparisonIgnoreCategoryConfiguration> delegate;

  @Autowired
  public ComparisonIgnoreCategoryMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_ignore_category",
        ConfigComparisonIgnoreCategoryCollection.class,
        ConfigComparisonIgnoreCategoryMapper.INSTANCE::dtoFromDao,
        ConfigComparisonIgnoreCategoryMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getIgnoreCategoryDetail()),
        (dst, src) -> dst.setIgnoreCategoryDetail(src.getIgnoreCategoryDetail()));
  }

  @Override
  public List<ComparisonIgnoreCategoryConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonIgnoreCategoryConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonIgnoreCategoryConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonIgnoreCategoryConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonIgnoreCategoryConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonIgnoreCategoryConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonIgnoreCategoryConfiguration configuration) {
    return delegate.insert(configuration);
  }
}
