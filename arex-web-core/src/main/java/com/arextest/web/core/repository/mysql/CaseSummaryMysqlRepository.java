package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.CaseSummaryRepository;
import com.arextest.web.model.dao.mongodb.iosummary.CaseSummaryCollection;
import com.arextest.web.model.dto.iosummary.CaseSummary;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code CaseSummaryRepositoryImpl}. The nested diffs list is
 * stored as a whole document, so {@code upsert} mirrors mongo's
 * {@code appendFullProperties} by merging the non-null incoming fields onto the
 * stored document. The mapstruct converter shares the simple name
 * {@code CaseSummaryMapper} with the MyBatis mapper, so it is referenced by its
 * fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class CaseSummaryMysqlRepository implements CaseSummaryRepository {

  private static final com.arextest.web.model.mapper.CaseSummaryMapper CONVERTER =
      com.arextest.web.model.mapper.CaseSummaryMapper.INSTANCE;

  private final CaseSummaryMapper mapper;

  @Override
  public boolean save(CaseSummary summary) {
    CaseSummaryCollection dao = CONVERTER.daoFromDto(summary);
    long now = System.currentTimeMillis();
    dao.setId(MysqlJsonSupport.newId());
    dao.setDataChangeCreateTime(now);
    dao.setDataChangeUpdateTime(now);
    mapper.insert(toEntity(dao));
    return dao.getId() != null;
  }

  @Override
  public boolean upsert(CaseSummary summary) {
    CaseSummaryCollection incoming = CONVERTER.daoFromDto(summary);
    long now = System.currentTimeMillis();
    CaseSummaryEntity existing = mapper.selectByPlanItemRecord(summary.getPlanId(),
        summary.getPlanItemId(), summary.getRecordId());
    if (existing != null) {
      String merged = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), incoming);
      CaseSummaryCollection stored =
          MysqlJsonSupport.readJson(merged, CaseSummaryCollection.class);
      stored.setId(existing.getId());
      stored.setDataChangeCreateTime(existing.getDataChangeCreateTime());
      stored.setDataChangeUpdateTime(now);
      mapper.updateById(toEntity(stored));
    } else {
      incoming.setId(MysqlJsonSupport.newId());
      incoming.setDataChangeCreateTime(now);
      incoming.setDataChangeUpdateTime(now);
      mapper.insert(toEntity(incoming));
    }
    return true;
  }

  @Override
  public List<CaseSummary> query(String planId, String planItemId) {
    return mapper.selectByPlanItem(planId, planItemId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), CaseSummaryCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<CaseSummary> queryCaseSummary(String planId, String planItemId,
      List<String> recordIds) {
    if (CollectionUtils.isEmpty(recordIds)) {
      return Collections.emptyList();
    }
    return mapper.selectByPlanItemRecords(planId, planItemId, recordIds).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), CaseSummaryCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  private CaseSummaryEntity toEntity(CaseSummaryCollection collection) {
    CaseSummaryEntity entity = new CaseSummaryEntity();
    entity.setId(collection.getId());
    entity.setPlanId(collection.getPlanId());
    entity.setPlanItemId(collection.getPlanItemId());
    entity.setRecordId(collection.getRecordId());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
