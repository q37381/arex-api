package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.mongo.ComparisonTransformConfigurationRepositoryImpl;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonTransformConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonTransformCollection;
import com.arextest.web.model.mapper.ConfigComparisonTransformMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonTransformConfigurationRepositoryImpl}.
 * Injected by <b>concrete type</b> (callers invoke the concrete-only
 * {@code queryConfigOfCategory}), so the mysql bean <b>extends</b> the mongo
 * impl and overrides every method. The insert de-duplication key uses the
 * {@code transformDetail.nodePath} sub-field, matching the mongo composite key.
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonTransformMysqlRepository
    extends ComparisonTransformConfigurationRepositoryImpl {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonTransformCollection,
      ComparisonTransformConfiguration> delegate;

  @Autowired
  public ComparisonTransformMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_transform",
        ConfigComparisonTransformCollection.class,
        ConfigComparisonTransformMapper.INSTANCE::dtoFromDao,
        ConfigComparisonTransformMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(
            c.getTransformDetail() == null ? null : c.getTransformDetail().getNodePath()),
        (dst, src) -> dst.setTransformDetail(src.getTransformDetail()));
  }

  @Override
  public List<ComparisonTransformConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonTransformConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonTransformConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonTransformConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonTransformConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonTransformConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonTransformConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonTransformConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }

  @Override
  public ComparisonTransformConfiguration queryById(String id) {
    return delegate.queryById(id);
  }

  @Override
  public List<ComparisonTransformConfiguration> queryConfigOfCategory(String appId,
      String operationId, List<String> dependencyIds) {
    return delegate.queryConfigOfCategory(appId, operationId, dependencyIds);
  }
}
