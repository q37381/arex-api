package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.FSInterfaceRepository;
import com.arextest.web.model.dao.mongodb.FSInterfaceCollection;
import com.arextest.web.model.dao.mongodb.entity.AddressDao;
import com.arextest.web.model.dto.filesystem.FSInterfaceDto;
import com.arextest.web.model.dto.filesystem.FSItemDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link FSInterfaceRepository}, active when
 * arex.api.repository.type=mysql (the default). The full interface is stored as
 * a JSON `doc`; the mapstruct FSInterfaceMapper (referenced by FQN as CONVERTER,
 * because the mybatis mapper of this package has the same simple name) keeps
 * dto/collection mapping identical to mongo, and saveInterface mirrors
 * appendFullProperties by merging only non-null fields onto the stored doc.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class FSInterfaceMysqlRepository implements FSInterfaceRepository {

  private static final String GET_METHOD = "GET";
  private static final com.arextest.web.model.mapper.FSInterfaceMapper CONVERTER =
      com.arextest.web.model.mapper.FSInterfaceMapper.INSTANCE;

  private final FSInterfaceMapper fsInterfaceMapper;

  @Override
  public String initInterface(String parentId, Integer parentNodeType, String workspaceId,
      String name) {
    FSInterfaceCollection collection = new FSInterfaceCollection();
    collection.setWorkspaceId(workspaceId);
    collection.setParentId(parentId);
    collection.setParentNodeType(parentNodeType);
    AddressDao addressDao = new AddressDao();
    addressDao.setMethod(GET_METHOD);
    collection.setAddress(addressDao);
    collection.setName(name);
    collection.setId(MysqlJsonSupport.newId());
    long now = System.currentTimeMillis();
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    fsInterfaceMapper.upsert(toEntity(collection));
    return collection.getId();
  }

  @Override
  public Boolean removeInterface(String id) {
    return fsInterfaceMapper.deleteById(id) > 0;
  }

  @Override
  public Boolean removeInterfaces(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return false;
    }
    return fsInterfaceMapper.deleteByIds(ids) > 0;
  }

  @Override
  public FSInterfaceDto saveInterface(FSInterfaceDto interfaceDto) {
    FSInterfaceCollection collection = CONVERTER.daoFromDto(interfaceDto);
    long now = System.currentTimeMillis();
    if (StringUtils.isBlank(collection.getId())) {
      collection.setId(MysqlJsonSupport.newId());
      collection.setDataChangeCreateTime(now);
      collection.setDataChangeUpdateTime(now);
      fsInterfaceMapper.upsert(toEntity(collection));
      return CONVERTER.dtoFromDao(collection);
    }
    FSInterfaceEntity existing = fsInterfaceMapper.selectById(collection.getId());
    if (existing == null) {
      return null;
    }
    collection.setDataChangeUpdateTime(now);
    String mergedDoc = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), collection);
    FSInterfaceCollection merged =
        MysqlJsonSupport.readJson(mergedDoc, FSInterfaceCollection.class);
    fsInterfaceMapper.upsert(toEntity(merged));
    return CONVERTER.dtoFromDao(merged);
  }

  @Override
  public FSInterfaceDto queryInterface(String id) {
    FSInterfaceEntity entity = fsInterfaceMapper.selectById(id);
    if (entity == null) {
      return null;
    }
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public List<FSItemDto> queryInterfaces(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return new ArrayList<>();
    }
    return fsInterfaceMapper.selectByIds(ids).stream()
        .map(FSInterfaceMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public String duplicate(FSInterfaceDto dto) {
    FSInterfaceCollection collection = CONVERTER.daoFromDto(dto);
    collection.setId(
        StringUtils.isBlank(collection.getId()) ? MysqlJsonSupport.newId() : collection.getId());
    long now = System.currentTimeMillis();
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    fsInterfaceMapper.upsert(toEntity(collection));
    return collection.getId();
  }

  @Override
  public List<FSInterfaceDto> queryInterfaces(String workspaceId, String name,
      List<String> includeLabels, List<String> excludeLabels, Integer pageSize) {
    String nameParam = StringUtils.isEmpty(name) ? null : name;
    return fsInterfaceMapper.selectByWorkspace(workspaceId, nameParam).stream()
        .map(FSInterfaceMysqlRepository::toCollection)
        .filter(collection -> matchLabels(collection.getLabelIds(), includeLabels, excludeLabels))
        .limit(pageSize == null ? Long.MAX_VALUE : pageSize)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<FSInterfaceDto> queryInterfaceByParentIds(List<String> parentIds) {
    if (CollectionUtils.isEmpty(parentIds)) {
      return new ArrayList<>();
    }
    return fsInterfaceMapper.selectByParentIds(parentIds).stream()
        .map(FSInterfaceMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  private static boolean matchLabels(Set<String> labelIds, List<String> includeLabels,
      List<String> excludeLabels) {
    if (CollectionUtils.isNotEmpty(includeLabels)
        && (CollectionUtils.isEmpty(labelIds) || labelIds.stream().noneMatch(includeLabels::contains))) {
      return false;
    }
    if (CollectionUtils.isNotEmpty(excludeLabels)
        && CollectionUtils.isNotEmpty(labelIds) && labelIds.stream().anyMatch(excludeLabels::contains)) {
      return false;
    }
    return true;
  }

  private static FSInterfaceEntity toEntity(FSInterfaceCollection collection) {
    FSInterfaceEntity entity = new FSInterfaceEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceId(collection.getWorkspaceId());
    entity.setParentId(collection.getParentId());
    entity.setName(collection.getName());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }

  private static FSInterfaceCollection toCollection(FSInterfaceEntity entity) {
    if (entity == null) {
      return null;
    }
    return MysqlJsonSupport.readJson(entity.getDoc(), FSInterfaceCollection.class);
  }
}
