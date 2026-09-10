package com.arextest.web.core.repository.mysql;

import com.arextest.common.cache.CacheProvider;
import com.arextest.common.cache.LockWrapper;
import com.arextest.web.core.repository.FSTreeRepository;
import com.arextest.web.model.dao.mongodb.FSTreeCollection;
import com.arextest.web.model.dao.mongodb.entity.FSNode;
import com.arextest.web.model.dto.filesystem.FSTreeDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link FSTreeRepository}, active when
 * arex.api.repository.type=mysql (the default). The distributed lock used by the
 * functional-update variant is the same shared CacheProvider as the mongo
 * edition, and the mapstruct FSTreeMapper (referenced by FQN as CONVERTER,
 * because the mybatis mapper of this package has the same simple name) keeps
 * dto/collection mapping identical.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class FSTreeMysqlRepository implements FSTreeRepository {

  private static final com.arextest.web.model.mapper.FSTreeMapper CONVERTER =
      com.arextest.web.model.mapper.FSTreeMapper.INSTANCE;

  private final FSTreeMapper fsTreeMapper;
  private final CacheProvider cacheProvider;

  @Value("${arex.api.redis.lease-time}")
  private long redisLeaseTime;

  @Override
  public FSTreeDto initFSTree(FSTreeDto dto) {
    FSTreeEntity entity = toEntity(CONVERTER.daoFromDto(dto));
    if (StringUtils.isBlank(entity.getId())) {
      entity.setId(MysqlJsonSupport.newId());
    }
    long now = System.currentTimeMillis();
    entity.setDataChangeCreateTime(now);
    entity.setDataChangeUpdateTime(now);
    fsTreeMapper.upsert(entity);
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public FSTreeDto updateFSTree(FSTreeDto dto) {
    FSTreeEntity entity = toEntity(CONVERTER.daoFromDto(dto));
    if (StringUtils.isBlank(entity.getId())) {
      entity.setId(MysqlJsonSupport.newId());
    }
    long now = System.currentTimeMillis();
    FSTreeEntity existing = fsTreeMapper.selectById(entity.getId());
    if (existing != null) {
      mergeNonNull(entity, existing);
      entity.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    } else {
      entity.setDataChangeCreateTime(now);
    }
    entity.setDataChangeUpdateTime(now);
    fsTreeMapper.upsert(entity);
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public FSTreeDto updateFSTree(String workspaceId, UnaryOperator<FSTreeDto> unaryOperator) {
    LockWrapper lock = cacheProvider.getLock(workspaceId);
    try {
      lock.lock(redisLeaseTime, TimeUnit.SECONDS);
      FSTreeDto workspace = queryFSTreeById(workspaceId);
      workspace = unaryOperator.apply(workspace);
      if (workspace == null) {
        return null;
      }
      FSTreeEntity entity = toEntity(CONVERTER.daoFromDto(workspace));
      entity.setId(workspaceId);
      long now = System.currentTimeMillis();
      FSTreeEntity existing = fsTreeMapper.selectById(workspaceId);
      entity.setDataChangeCreateTime(existing != null ? existing.getDataChangeCreateTime() : now);
      entity.setDataChangeUpdateTime(now);
      fsTreeMapper.upsert(entity);
      return CONVERTER.dtoFromDao(toCollection(entity));
    } catch (Exception e) {
      LOGGER.error("Failed to update workspace.", e);
    } finally {
      lock.unlock();
    }
    return null;
  }

  @Override
  public FSTreeDto queryFSTreeById(String id) {
    return CONVERTER.dtoFromDao(toCollection(fsTreeMapper.selectById(id)));
  }

  @Override
  public List<FSTreeDto> queryFSTreeByIds(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return new ArrayList<>();
    }
    return fsTreeMapper.selectByIds(ids).stream()
        .map(FSTreeMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public Boolean deleteFSTree(String id) {
    return fsTreeMapper.deleteById(id) > 0;
  }

  private static void mergeNonNull(FSTreeEntity target, FSTreeEntity existing) {
    if (target.getWorkspaceName() == null) {
      target.setWorkspaceName(existing.getWorkspaceName());
    }
    if (target.getUserName() == null) {
      target.setUserName(existing.getUserName());
    }
    if (target.getRoots() == null) {
      target.setRoots(existing.getRoots());
    }
  }

  private static FSTreeEntity toEntity(FSTreeCollection collection) {
    FSTreeEntity entity = new FSTreeEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceName(collection.getWorkspaceName());
    entity.setUserName(collection.getUserName());
    entity.setRoots(MysqlJsonSupport.writeJson(collection.getRoots()));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }

  private static FSTreeCollection toCollection(FSTreeEntity entity) {
    if (entity == null) {
      return null;
    }
    FSTreeCollection collection = new FSTreeCollection();
    collection.setId(entity.getId());
    collection.setWorkspaceName(entity.getWorkspaceName());
    collection.setUserName(entity.getUserName());
    collection.setRoots(MysqlJsonSupport.readJson(entity.getRoots(),
        new TypeReference<List<FSNode>>() {
        }));
    collection.setDataChangeCreateTime(entity.getDataChangeCreateTime());
    collection.setDataChangeUpdateTime(entity.getDataChangeUpdateTime());
    return collection;
  }
}
