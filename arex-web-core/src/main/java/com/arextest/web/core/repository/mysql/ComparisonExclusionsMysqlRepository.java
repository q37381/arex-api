package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.mongo.ComparisonExclusionsConfigurationRepositoryImpl;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonExclusionsConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonExclusionsCollection;
import com.arextest.web.model.mapper.ConfigComparisonExclusionsMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonExclusionsConfigurationRepositoryImpl}.
 * This repository is injected by <b>concrete type</b> (callers invoke the
 * concrete-only {@code queryConfigOfCategory}), so the mysql bean
 * <b>extends</b> the mongo impl and overrides every method - keeping the
 * concrete type injectable while routing all persistence to mysql. The parent's
 * {@code MongoTemplate} field is {@code @Autowired(required = false)} so this
 * bean can be constructed without a MongoTemplate in mysql mode (it is never
 * dereferenced because every method is overridden).
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonExclusionsMysqlRepository
    extends ComparisonExclusionsConfigurationRepositoryImpl {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonExclusionsCollection,
      ComparisonExclusionsConfiguration> delegate;

  @Autowired
  public ComparisonExclusionsMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "ConfigComparisonExclusions",
        ConfigComparisonExclusionsCollection.class,
        ConfigComparisonExclusionsMapper.INSTANCE::dtoFromDao,
        ConfigComparisonExclusionsMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getExclusions()),
        (dst, src) -> dst.setExclusions(src.getExclusions()));
  }

  @Override
  public List<ComparisonExclusionsConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonExclusionsConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonExclusionsConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonExclusionsConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonExclusionsConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonExclusionsConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonExclusionsConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonExclusionsConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }

  @Override
  public ComparisonExclusionsConfiguration queryById(String id) {
    return delegate.queryById(id);
  }

  @Override
  public List<ComparisonExclusionsConfiguration> queryConfigOfCategory(String appId,
      String operationId, List<String> dependencyIds) {
    return delegate.queryConfigOfCategory(appId, operationId, dependencyIds);
  }
}
