package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.FSTraceLogRepository;
import com.arextest.web.model.dao.mongodb.FSTraceLogCollection;
import com.arextest.web.model.dto.filesystem.FSTraceLogDto;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link FSTraceLogRepository}, active when
 * arex.api.repository.type=mysql (the default). The shared mapstruct
 * FSTraceLogMapper (referenced by FQN as CONVERTER, because the mybatis mapper
 * of this package has the same simple name) still handles the zstd compression
 * of node / items, so the persisted strings are identical to the mongo edition.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class FSTraceLogMysqlRepository implements FSTraceLogRepository {

  private static final com.arextest.web.model.mapper.FSTraceLogMapper CONVERTER =
      com.arextest.web.model.mapper.FSTraceLogMapper.INSTANCE;

  private final FSTraceLogMapper fsTraceLogMapper;

  @Override
  public boolean saveTraceLog(FSTraceLogDto traceLogDto) {
    FSTraceLogCollection collection = CONVERTER.daoFromDto(traceLogDto);
    FSTraceLogEntity entity = toEntity(collection);
    entity.setId(MysqlJsonSupport.newId());
    long now = System.currentTimeMillis();
    entity.setDataChangeCreateTime(now);
    entity.setDataChangeUpdateTime(now);
    fsTraceLogMapper.insert(entity);
    return StringUtils.isNotBlank(entity.getId());
  }

  @Override
  public FSTraceLogDto queryTraceLog(String id) {
    return CONVERTER.dtoFromDao(toCollection(fsTraceLogMapper.selectById(id)));
  }

  @Override
  public List<FSTraceLogDto> queryTraceLogsByWorkspaceId(String workspaceId) {
    return fsTraceLogMapper.selectByWorkspaceId(workspaceId).stream()
        .map(FSTraceLogMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  private static FSTraceLogEntity toEntity(FSTraceLogCollection collection) {
    FSTraceLogEntity entity = new FSTraceLogEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceId(collection.getWorkspaceId());
    entity.setTraceType(collection.getTraceType());
    entity.setUserName(collection.getUserName());
    entity.setInfoId(collection.getInfoId());
    entity.setParentId(collection.getParentId());
    entity.setNode(collection.getNode());
    entity.setItems(collection.getItems());
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }

  private static FSTraceLogCollection toCollection(FSTraceLogEntity entity) {
    if (entity == null) {
      return null;
    }
    FSTraceLogCollection collection = new FSTraceLogCollection();
    collection.setId(entity.getId());
    collection.setWorkspaceId(entity.getWorkspaceId());
    collection.setTraceType(entity.getTraceType() == null ? 0 : entity.getTraceType());
    collection.setUserName(entity.getUserName());
    collection.setInfoId(entity.getInfoId());
    collection.setParentId(entity.getParentId());
    collection.setNode(entity.getNode());
    collection.setItems(entity.getItems());
    collection.setDataChangeCreateTime(entity.getDataChangeCreateTime());
    collection.setDataChangeUpdateTime(entity.getDataChangeUpdateTime());
    return collection;
  }
}
