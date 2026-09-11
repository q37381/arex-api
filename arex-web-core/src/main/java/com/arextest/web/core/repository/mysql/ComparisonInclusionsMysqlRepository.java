package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonInclusionsConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonInclusionsCollection;
import com.arextest.web.model.mapper.ConfigComparisonInclusionsMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonInclusionsConfigurationRepositoryImpl}
 * (full interface method set).
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonInclusionsMysqlRepository
    implements ConfigRepositoryProvider<ComparisonInclusionsConfiguration> {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonInclusionsCollection,
      ComparisonInclusionsConfiguration> delegate;

  @Autowired
  public ComparisonInclusionsMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_inclusions",
        ConfigComparisonInclusionsCollection.class,
        ConfigComparisonInclusionsMapper.INSTANCE::dtoFromDao,
        ConfigComparisonInclusionsMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getInclusions()),
        (dst, src) -> dst.setInclusions(src.getInclusions()));
  }

  @Override
  public List<ComparisonInclusionsConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonInclusionsConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonInclusionsConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonInclusionsConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonInclusionsConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonInclusionsConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonInclusionsConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonInclusionsConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }

  @Override
  public ComparisonInclusionsConfiguration queryById(String id) {
    return delegate.queryById(id);
  }
}
