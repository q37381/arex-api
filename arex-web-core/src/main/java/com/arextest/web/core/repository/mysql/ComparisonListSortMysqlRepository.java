package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonListSortConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonListSortCollection;
import com.arextest.web.model.mapper.ConfigComparisonListSortMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonListSortConfigurationRepositoryImpl} (full
 * interface method set). The insert de-duplication key uses {@code listPath}
 * only (matching the mongo composite key), while update refreshes both
 * {@code listPath} and {@code keys}.
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonListSortMysqlRepository
    implements ConfigRepositoryProvider<ComparisonListSortConfiguration> {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonListSortCollection,
      ComparisonListSortConfiguration> delegate;

  @Autowired
  public ComparisonListSortMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_list_sort",
        ConfigComparisonListSortCollection.class,
        ConfigComparisonListSortMapper.INSTANCE::dtoFromDao,
        ConfigComparisonListSortMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getListPath()),
        (dst, src) -> {
          dst.setListPath(src.getListPath());
          dst.setKeys(src.getKeys());
        });
  }

  @Override
  public List<ComparisonListSortConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonListSortConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonListSortConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonListSortConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonListSortConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonListSortConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonListSortConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonListSortConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }

  @Override
  public ComparisonListSortConfiguration queryById(String id) {
    return delegate.queryById(id);
  }
}
