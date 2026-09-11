package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ComparisonReferenceConfiguration;
import com.arextest.web.model.dao.mongodb.ConfigComparisonReferenceCollection;
import com.arextest.web.model.mapper.ConfigComparisonReferenceMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ComparisonReferenceConfigurationRepositoryImpl} (full
 * interface method set). The insert de-duplication key uses both {@code pkPath}
 * and {@code fkPath} (matching the mongo composite key).
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ComparisonReferenceMysqlRepository
    implements ConfigRepositoryProvider<ComparisonReferenceConfiguration> {

  private final ComparisonConfigMysqlDelegate<ConfigComparisonReferenceCollection,
      ComparisonReferenceConfiguration> delegate;

  @Autowired
  public ComparisonReferenceMysqlRepository(ComparisonConfigMapper mapper) {
    this.delegate = new ComparisonConfigMysqlDelegate<>(mapper, "config_comparison_reference",
        ConfigComparisonReferenceCollection.class,
        ConfigComparisonReferenceMapper.INSTANCE::dtoFromDao,
        ConfigComparisonReferenceMapper.INSTANCE::daoFromDto,
        c -> MysqlJsonSupport.writeJson(c.getPkPath()) + "|" + MysqlJsonSupport.writeJson(
            c.getFkPath()),
        (dst, src) -> {
          dst.setPkPath(src.getPkPath());
          dst.setFkPath(src.getFkPath());
        });
  }

  @Override
  public List<ComparisonReferenceConfiguration> list() {
    return delegate.list();
  }

  @Override
  public List<ComparisonReferenceConfiguration> listBy(String appId) {
    return delegate.listBy(appId);
  }

  @Override
  public List<ComparisonReferenceConfiguration> listBy(String appId, String operationId) {
    return delegate.listBy(appId, operationId);
  }

  @Override
  public List<ComparisonReferenceConfiguration> queryByInterfaceIdAndOperationId(
      String interfaceId, String operationId) {
    return delegate.queryByInterfaceIdAndOperationId(interfaceId, operationId);
  }

  @Override
  public boolean update(ComparisonReferenceConfiguration configuration) {
    return delegate.update(configuration);
  }

  @Override
  public boolean remove(ComparisonReferenceConfiguration configuration) {
    return delegate.remove(configuration);
  }

  @Override
  public boolean insert(ComparisonReferenceConfiguration configuration) {
    return delegate.insert(configuration);
  }

  @Override
  public boolean insertList(List<ComparisonReferenceConfiguration> configurationList) {
    return delegate.insertList(configurationList);
  }

  @Override
  public boolean removeByAppId(String appId) {
    return delegate.removeByAppId(appId);
  }

  @Override
  public ComparisonReferenceConfiguration queryById(String id) {
    return delegate.queryById(id);
  }
}
