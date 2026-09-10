package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.FSFolderRepository;
import com.arextest.web.model.dao.mongodb.FSFolderCollection;
import com.arextest.web.model.dto.filesystem.FSFolderDto;
import com.arextest.web.model.dto.filesystem.FSItemDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link FSFolderRepository}, active when
 * arex.api.repository.type=mysql (the default). The shared mapstruct
 * FSFolderMapper (referenced by FQN as CONVERTER, because the mybatis mapper of
 * this package has the same simple name) keeps dto/collection mapping identical
 * to the mongo edition; saveFolder mirrors appendFullProperties by only
 * overwriting stored columns with non-null incoming values.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class FSFolderMysqlRepository implements FSFolderRepository {

  private static final com.arextest.web.model.mapper.FSFolderMapper CONVERTER =
      com.arextest.web.model.mapper.FSFolderMapper.INSTANCE;

  private final FSFolderMapper fsFolderMapper;

  @Override
  public String initFolder(String parentId, Integer parentNodeType, String workspaceId,
      String name) {
    FSFolderEntity entity = new FSFolderEntity();
    entity.setId(MysqlJsonSupport.newId());
    entity.setParentId(parentId);
    entity.setParentNodeType(parentNodeType);
    entity.setWorkspaceId(workspaceId);
    entity.setName(name);
    long now = System.currentTimeMillis();
    entity.setDataChangeCreateTime(now);
    entity.setDataChangeUpdateTime(now);
    fsFolderMapper.upsert(entity);
    return entity.getId();
  }

  @Override
  public Boolean removeFolder(String id) {
    try {
      fsFolderMapper.deleteById(id);
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  @Override
  public Boolean removeFolders(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return false;
    }
    return fsFolderMapper.deleteByIds(ids) > 0;
  }

  @Override
  public FSFolderDto queryById(String id) {
    return CONVERTER.dtoFromDao(toCollection(fsFolderMapper.selectById(id)));
  }

  @Override
  public String duplicate(FSFolderDto dto) {
    FSFolderEntity entity = toEntity(CONVERTER.daoFromDto(dto));
    if (StringUtils.isBlank(entity.getId())) {
      entity.setId(MysqlJsonSupport.newId());
    }
    long now = System.currentTimeMillis();
    entity.setDataChangeCreateTime(now);
    entity.setDataChangeUpdateTime(now);
    fsFolderMapper.upsert(entity);
    return entity.getId();
  }

  @Override
  public List<FSItemDto> queryByIds(List<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return new ArrayList<>();
    }
    return fsFolderMapper.selectByIds(ids).stream()
        .map(FSFolderMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public FSFolderDto saveFolder(FSFolderDto dto) {
    FSFolderEntity entity = toEntity(CONVERTER.daoFromDto(dto));
    long now = System.currentTimeMillis();
    if (StringUtils.isBlank(entity.getId())) {
      entity.setId(MysqlJsonSupport.newId());
      entity.setDataChangeCreateTime(now);
      entity.setDataChangeUpdateTime(now);
      fsFolderMapper.upsert(entity);
      return CONVERTER.dtoFromDao(toCollection(entity));
    }
    FSFolderEntity existing = fsFolderMapper.selectById(entity.getId());
    if (existing == null) {
      return null;
    }
    mergeNonNull(entity, existing);
    entity.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(now);
    fsFolderMapper.upsert(entity);
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public List<FSFolderDto> queryFolders(String workspaceId, String name,
      List<String> includeLabels, List<String> excludeLabels, Integer pageSize) {
    String nameParam = StringUtils.isEmpty(name) ? null : name;
    return fsFolderMapper.selectByWorkspace(workspaceId, nameParam, pageSize).stream()
        .map(FSFolderMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<FSItemDto> queryByIdsByParentIds(List<String> parentIds) {
    if (CollectionUtils.isEmpty(parentIds)) {
      return new ArrayList<>();
    }
    return fsFolderMapper.selectByParentIds(parentIds).stream()
        .map(FSFolderMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  private static void mergeNonNull(FSFolderEntity target, FSFolderEntity existing) {
    if (target.getName() == null) {
      target.setName(existing.getName());
    }
    if (target.getWorkspaceId() == null) {
      target.setWorkspaceId(existing.getWorkspaceId());
    }
    if (target.getParentId() == null) {
      target.setParentId(existing.getParentId());
    }
    if (target.getParentNodeType() == null) {
      target.setParentNodeType(existing.getParentNodeType());
    }
    if (target.getCustomTags() == null) {
      target.setCustomTags(existing.getCustomTags());
    }
  }

  private static FSFolderEntity toEntity(FSFolderCollection collection) {
    FSFolderEntity entity = new FSFolderEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceId(collection.getWorkspaceId());
    entity.setParentId(collection.getParentId());
    entity.setName(collection.getName());
    entity.setParentNodeType(collection.getParentNodeType());
    entity.setCustomTags(MysqlJsonSupport.writeJson(collection.getCustomTags()));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }

  private static FSFolderCollection toCollection(FSFolderEntity entity) {
    if (entity == null) {
      return null;
    }
    FSFolderCollection collection = new FSFolderCollection();
    collection.setId(entity.getId());
    collection.setWorkspaceId(entity.getWorkspaceId());
    collection.setParentId(entity.getParentId());
    collection.setName(entity.getName());
    collection.setParentNodeType(entity.getParentNodeType());
    collection.setCustomTags(
        MysqlJsonSupport.readJson(entity.getCustomTags(), new TypeReference<Map<String, Object>>() {
        }));
    collection.setDataChangeCreateTime(entity.getDataChangeCreateTime());
    collection.setDataChangeUpdateTime(entity.getDataChangeUpdateTime());
    return collection;
  }
}
