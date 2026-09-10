package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.contract.contracts.common.enums.CompareConfigType;
import com.arextest.web.model.contract.contracts.config.replay.AbstractComparisonDetailsConfiguration;
import com.arextest.web.model.dao.mongodb.entity.AbstractComparisonDetails;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * Shared mysql persistence logic of the seven comparison-config repositories
 * (the mongo {@code Comparison*ConfigurationRepositoryImpl} over collections
 * extending {@code AbstractComparisonDetails}). Every concrete repository
 * supplies only what differs: the table name, the mongo collection type, the
 * mapstruct converters, the detail-key extractor (the repo-specific field(s)
 * forming the insert de-duplication composite key) and the detail copier (the
 * field(s) touched by update).
 *
 * <p>Faithfully mirrors the mongo semantics: composite-key upsert on insert
 * (returning true), detail+expiration-only update (returning modified>0),
 * deletedCount-style boolean returns, {@code REPLAY_MAIN} scoping and the
 * {@code queryByInterfaceIdAndOperationId} / {@code queryConfigOfCategory}
 * OR-criteria.
 */
@Slf4j
public class ComparisonConfigMysqlDelegate<C extends AbstractComparisonDetails,
    DTO extends AbstractComparisonDetailsConfiguration> {

  private final ComparisonConfigMapper mapper;
  private final String table;
  private final Class<C> collectionClass;
  private final Function<C, DTO> toDto;
  private final Function<DTO, C> toDao;
  private final Function<C, String> detailKeyFn;
  private final BiConsumer<C, C> detailCopier;

  public ComparisonConfigMysqlDelegate(ComparisonConfigMapper mapper, String table,
      Class<C> collectionClass, Function<C, DTO> toDto, Function<DTO, C> toDao,
      Function<C, String> detailKeyFn, BiConsumer<C, C> detailCopier) {
    this.mapper = mapper;
    this.table = table;
    this.collectionClass = collectionClass;
    this.toDto = toDto;
    this.toDao = toDao;
    this.detailKeyFn = detailKeyFn;
    this.detailCopier = detailCopier;
  }

  public List<DTO> list() {
    throw new UnsupportedOperationException("this method is not implemented");
  }

  public List<DTO> listBy(String appId) {
    return mapper.listByAppId(table, appId).stream().map(this::dto).collect(Collectors.toList());
  }

  public List<DTO> listBy(String appId, String operationId) {
    return mapper.listByAppIdOperationId(table, appId, operationId,
            CompareConfigType.REPLAY_MAIN.getCodeValue()).stream()
        .map(this::dto).collect(Collectors.toList());
  }

  public List<DTO> queryByInterfaceIdAndOperationId(String interfaceId, String operationId) {
    return mapper.queryByInterfaceIdAndOperationId(table, interfaceId, operationId).stream()
        .map(this::dto).collect(Collectors.toList());
  }

  public List<DTO> queryConfigOfCategory(String appId, String operationId,
      List<String> dependencyIds) {
    return mapper.queryConfigOfCategory(table, appId, CompareConfigType.REPLAY_MAIN.getCodeValue(),
            operationId, dependencyIds).stream()
        .map(this::dto).collect(Collectors.toList());
  }

  public DTO queryById(String id) {
    ComparisonConfigEntity entity = mapper.selectById(table, id);
    return entity == null ? null : dto(entity);
  }

  public boolean update(DTO configuration) {
    ComparisonConfigEntity existing = mapper.selectById(table, configuration.getId());
    if (existing == null) {
      return false;
    }
    C incoming = toDao.apply(configuration);
    C stored = MysqlJsonSupport.readJson(existing.getDoc(), collectionClass);
    if (stored == null) {
      stored = incoming;
    } else {
      detailCopier.accept(stored, incoming);
      stored.setExpirationType(incoming.getExpirationType());
      stored.setExpirationDate(incoming.getExpirationDate());
    }
    stored.setId(existing.getId());
    stored.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    stored.setDataChangeUpdateTime(System.currentTimeMillis());
    return mapper.updateById(table, toEntity(stored)) > 0;
  }

  public boolean remove(DTO configuration) {
    return mapper.deleteById(table, configuration.getId()) > 0;
  }

  public boolean removeByAppId(String appId) {
    return mapper.deleteByAppId(table, appId) > 0;
  }

  public boolean insert(DTO configuration) {
    C collection = toDao.apply(configuration);
    long now = System.currentTimeMillis();
    ComparisonConfigEntity existing = mapper.selectByCompositeKey(table, collection.getAppId(),
        collection.getOperationId(), collection.getCompareConfigType(),
        collection.getFsInterfaceId(), collection.getDependencyId(), detailKeyFn.apply(collection));
    if (existing != null) {
      String mergedDoc = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), collection);
      C merged = MysqlJsonSupport.readJson(mergedDoc, collectionClass);
      if (merged == null) {
        merged = collection;
      }
      merged.setId(existing.getId());
      merged.setDataChangeCreateTime(existing.getDataChangeCreateTime());
      merged.setDataChangeUpdateTime(now);
      mapper.updateById(table, toEntity(merged));
      return true;
    }
    collection.setId(MysqlJsonSupport.newId());
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    mapper.insert(table, toEntity(collection));
    return true;
  }

  public boolean insertList(List<DTO> configurationList) {
    if (configurationList == null || configurationList.isEmpty()) {
      return false;
    }
    try {
      for (DTO configuration : configurationList) {
        insert(configuration);
      }
    } catch (Exception e) {
      LOGGER.error("comparison config insertList failed, table:{}", table, e);
      return false;
    }
    return true;
  }

  private DTO dto(ComparisonConfigEntity entity) {
    C collection = MysqlJsonSupport.readJson(entity.getDoc(), collectionClass);
    return collection == null ? null : toDto.apply(collection);
  }

  private ComparisonConfigEntity toEntity(C collection) {
    ComparisonConfigEntity entity = new ComparisonConfigEntity();
    entity.setId(collection.getId());
    entity.setAppId(collection.getAppId());
    entity.setOperationId(collection.getOperationId());
    entity.setCompareConfigType(collection.getCompareConfigType());
    entity.setFsInterfaceId(collection.getFsInterfaceId());
    entity.setDependencyId(collection.getDependencyId());
    entity.setDetailKey(detailKeyFn.apply(collection));
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
