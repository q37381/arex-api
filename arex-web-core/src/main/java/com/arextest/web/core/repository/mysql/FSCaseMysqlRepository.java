package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.FSCaseRepository;
import com.arextest.web.model.dao.mongodb.FSCaseCollection;
import com.arextest.web.model.dao.mongodb.entity.KeyValuePairDao;
import com.arextest.web.model.dto.filesystem.FSCaseDto;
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
 * Mysql implementation of {@link FSCaseRepository}, active when
 * arex.api.repository.type=mysql (the default). The full case is stored as a JSON
 * `doc`; the mapstruct FSCaseMapper (referenced by FQN as CONVERTER, because the
 * mybatis mapper of this package has the same simple name) keeps dto/collection
 * mapping identical to mongo. getCompareMsg is a no-op here exactly as in mongo,
 * because the comparisonMsg field is commented out of both the collection and the
 * dto.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class FSCaseMysqlRepository implements FSCaseRepository {

  private static final String RECORD_ID_KEY = "arex-record-id";
  private static final com.arextest.web.model.mapper.FSCaseMapper CONVERTER =
      com.arextest.web.model.mapper.FSCaseMapper.INSTANCE;

  private final FSCaseMapper fsCaseMapper;

  @Override
  public String initCase(String parentId, Integer parentNodeType, String workspaceId, String name) {
    FSCaseCollection collection = new FSCaseCollection();
    collection.setWorkspaceId(workspaceId);
    collection.setParentId(parentId);
    collection.setParentNodeType(parentNodeType);
    collection.setName(name);
    collection.setId(MysqlJsonSupport.newId());
    long now = System.currentTimeMillis();
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    fsCaseMapper.upsert(toEntity(collection));
    return collection.getId();
  }

  @Override
  public Boolean removeCase(String id) {
    fsCaseMapper.deleteById(id);
    return true;
  }

  @Override
  public Boolean removeCases(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return false;
    }
    return fsCaseMapper.deleteByIds(ids) > 0;
  }

  @Override
  public FSCaseDto saveCase(FSCaseDto dto) {
    FSCaseCollection collection = CONVERTER.daoFromDto(dto);
    long now = System.currentTimeMillis();
    if (StringUtils.isBlank(collection.getId())) {
      if (collection.getDataChangeCreateTime() == null
          && collection.getDataChangeUpdateTime() == null) {
        collection.setDataChangeCreateTime(now);
        collection.setDataChangeUpdateTime(now);
      }
      if (collection.getRecordId() == null && CollectionUtils.isNotEmpty(collection.getHeaders())) {
        collection.setRecordId(collection.getHeaders().stream()
            .filter(header -> StringUtils.equals(header.getKey(), RECORD_ID_KEY))
            .map(KeyValuePairDao::getValue).findAny().orElse(null));
      }
      collection.setId(MysqlJsonSupport.newId());
      fsCaseMapper.upsert(toEntity(collection));
      return CONVERTER.dtoFromDao(collection);
    }
    FSCaseEntity existing = fsCaseMapper.selectById(collection.getId());
    if (existing == null) {
      return null;
    }
    collection.setDataChangeUpdateTime(now);
    String mergedDoc = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), collection);
    FSCaseCollection merged = MysqlJsonSupport.readJson(mergedDoc, FSCaseCollection.class);
    fsCaseMapper.upsert(toEntity(merged));
    return CONVERTER.dtoFromDao(merged);
  }

  @Override
  public boolean updateCase(FSCaseDto dto) {
    if (StringUtils.isBlank(dto.getId())) {
      return false;
    }
    FSCaseEntity existing = fsCaseMapper.selectById(dto.getId());
    if (existing == null) {
      // mongo findAndModify (no upsert) matches nothing yet updateCase returns true
      return true;
    }
    FSCaseCollection collection = CONVERTER.daoFromDto(dto);
    collection.setDataChangeUpdateTime(System.currentTimeMillis());
    String mergedDoc = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), collection);
    FSCaseCollection merged = MysqlJsonSupport.readJson(mergedDoc, FSCaseCollection.class);
    fsCaseMapper.upsert(toEntity(merged));
    return true;
  }

  @Override
  public FSCaseDto queryCase(String id, boolean getCompareMsg) {
    FSCaseEntity entity = fsCaseMapper.selectById(id);
    if (entity == null) {
      return null;
    }
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public List<FSItemDto> queryCases(List<String> ids, boolean getCompareMsg) {
    if (CollectionUtils.isEmpty(ids)) {
      return new ArrayList<>();
    }
    return fsCaseMapper.selectByIds(ids).stream()
        .map(FSCaseMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public String duplicate(FSCaseDto dto) {
    FSCaseCollection collection = CONVERTER.daoFromDto(dto);
    collection.setId(
        StringUtils.isBlank(collection.getId()) ? MysqlJsonSupport.newId() : collection.getId());
    long now = System.currentTimeMillis();
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    fsCaseMapper.upsert(toEntity(collection));
    return collection.getId();
  }

  @Override
  public List<FSItemDto> queryCases(String workspaceId, String name, List<String> includeLabels,
      List<String> excludeLabels, Integer pageSize) {
    String nameParam = StringUtils.isEmpty(name) ? null : name;
    return fsCaseMapper.selectByWorkspace(workspaceId, nameParam).stream()
        .map(FSCaseMysqlRepository::toCollection)
        .filter(collection -> matchLabels(collection.getLabelIds(), includeLabels, excludeLabels))
        .limit(pageSize == null ? Long.MAX_VALUE : pageSize)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<FSItemDto> queryCasesByParentIds(List<String> parentIds) {
    if (CollectionUtils.isEmpty(parentIds)) {
      return new ArrayList<>();
    }
    return fsCaseMapper.selectByParentIds(parentIds).stream()
        .map(FSCaseMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  private static boolean matchLabels(Set<String> labelIds, List<String> includeLabels,
      List<String> excludeLabels) {
    if (CollectionUtils.isNotEmpty(includeLabels)
        && (CollectionUtils.isEmpty(labelIds)
            || labelIds.stream().noneMatch(includeLabels::contains))) {
      return false;
    }
    if (CollectionUtils.isNotEmpty(excludeLabels) && CollectionUtils.isNotEmpty(labelIds)
        && labelIds.stream().anyMatch(excludeLabels::contains)) {
      return false;
    }
    return true;
  }

  private static FSCaseEntity toEntity(FSCaseCollection collection) {
    FSCaseEntity entity = new FSCaseEntity();
    entity.setId(collection.getId());
    entity.setWorkspaceId(collection.getWorkspaceId());
    entity.setParentId(collection.getParentId());
    entity.setName(collection.getName());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }

  private static FSCaseCollection toCollection(FSCaseEntity entity) {
    if (entity == null) {
      return null;
    }
    return MysqlJsonSupport.readJson(entity.getDoc(), FSCaseCollection.class);
  }
}
