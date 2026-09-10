package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.EnvironmentRepository;
import com.arextest.web.model.dao.mongodb.EnvironmentCollection;
import com.arextest.web.model.dto.EnvironmentDto;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code EnvironmentRepositoryImpl}. The nested key-values list
 * is stored as a whole-document JSON, so {@code saveEnvironment} mirrors mongo's
 * {@code appendFullProperties} by merging the non-null incoming fields onto the
 * stored document instead of overwriting it. The mapstruct converter shares the
 * simple name {@code EnvironmentMapper} with the MyBatis mapper, so it is
 * referenced by its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class EnvironmentMysqlRepository implements EnvironmentRepository {

  private static final com.arextest.web.model.mapper.EnvironmentMapper CONVERTER =
      com.arextest.web.model.mapper.EnvironmentMapper.INSTANCE;

  private final EnvironmentMapper mapper;

  @Override
  public EnvironmentDto initEnvironment(EnvironmentDto environment) {
    EnvironmentCollection dao = CONVERTER.daoFromDto(environment);
    long now = System.currentTimeMillis();
    dao.setId(MysqlJsonSupport.newId());
    dao.setDataChangeCreateTime(now);
    dao.setDataChangeUpdateTime(now);
    mapper.insert(toEntity(dao));
    return CONVERTER.dtoFromDao(dao);
  }

  @Override
  public EnvironmentDto saveEnvironment(EnvironmentDto environment) {
    EnvironmentCollection dao = CONVERTER.daoFromDto(environment);
    long now = System.currentTimeMillis();
    EnvironmentEntity existing = StringUtils.isEmpty(environment.getId()) ? null
        : mapper.selectById(environment.getId());
    if (existing == null) {
      if (StringUtils.isEmpty(dao.getId())) {
        dao.setId(MysqlJsonSupport.newId());
      }
      dao.setDataChangeCreateTime(now);
      dao.setDataChangeUpdateTime(now);
      mapper.insert(toEntity(dao));
      return CONVERTER.dtoFromDao(dao);
    }
    String merged = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), dao);
    EnvironmentCollection result = MysqlJsonSupport.readJson(merged, EnvironmentCollection.class);
    result.setId(existing.getId());
    result.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    result.setDataChangeUpdateTime(now);
    mapper.updateById(toEntity(result));
    return CONVERTER.dtoFromDao(result);
  }

  @Override
  public boolean removeEnvironment(String id) {
    return mapper.deleteById(id) > 0;
  }

  @Override
  public List<EnvironmentDto> queryEnvsByWorkspace(String workspaceId) {
    return mapper.selectByWorkspaceId(workspaceId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), EnvironmentCollection.class))
        .filter(java.util.Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public EnvironmentDto queryById(String id) {
    EnvironmentEntity entity = mapper.selectById(id);
    if (entity == null) {
      return null;
    }
    return CONVERTER.dtoFromDao(
        MysqlJsonSupport.readJson(entity.getDoc(), EnvironmentCollection.class));
  }

  private EnvironmentEntity toEntity(EnvironmentCollection collection) {
    EnvironmentEntity entity = new EnvironmentEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceId(collection.getWorkspaceId());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
