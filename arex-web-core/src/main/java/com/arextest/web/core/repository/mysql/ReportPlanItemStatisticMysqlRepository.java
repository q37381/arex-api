package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.mongo.ReportPlanItemStatisticRepositoryImpl;
import com.arextest.web.model.dao.mongodb.ReportPlanItemStatisticCollection;
import com.arextest.web.model.dto.PlanItemDto;
import com.arextest.web.model.enums.ReplayStatusType;
import com.arextest.web.model.mapper.PlanItemMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ReportPlanItemStatisticRepositoryImpl}. This repo is
 * injected by <b>concrete type</b> (e.g. {@code ReplayInfoService} declares a
 * {@code ReportPlanItemStatisticRepositoryImpl} field), so the mysql bean
 * <b>extends</b> the mongo impl and overrides every method - keeping the
 * concrete type injectable while routing all persistence to mysql. The parent's
 * {@code MongoTemplate} field is {@code @Autowired(required = false)} so this
 * bean can be built without a MongoTemplate in mysql mode (never dereferenced
 * because every method is overridden).
 *
 * <p>The mongo collection nests three count maps mutated with atomic
 * {@code inc}/{@code set} inside {@code findAndModify(upsert)}; here the whole
 * document is JSON in {@code doc} and those mutations become a
 * read-modify-write located by the promoted planItemId column.
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ReportPlanItemStatisticMysqlRepository
    extends ReportPlanItemStatisticRepositoryImpl {

  private static final PlanItemMapper CONVERTER = PlanItemMapper.INSTANCE;

  private final ReportPlanItemStatisticMapper mapper;

  @Autowired
  public ReportPlanItemStatisticMysqlRepository(ReportPlanItemStatisticMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public PlanItemDto updatePlanItems(PlanItemDto planItem) {
    long now = System.currentTimeMillis();
    ReportPlanItemStatisticEntity existing = mapper.selectByPlanItemId(planItem.getPlanItemId());
    boolean isNew = existing == null;
    ReportPlanItemStatisticCollection stored = loadOrNew(existing);
    if (isNew) {
      // setOnInsert semantics: written only when the row is first created
      stored.setPlanItemId(planItem.getPlanItemId());
      stored.setPlanId(planItem.getPlanId());
      stored.setOperationId(planItem.getOperationId());
      stored.setOperationName(planItem.getOperationName());
      stored.setServiceName(planItem.getServiceName());
      stored.setStatus(ReplayStatusType.INIT);
    }
    if (stored.getPlanItemId() == null) {
      stored.setPlanItemId(planItem.getPlanItemId());
    }
    if (stored.getCases() == null) {
      stored.setCases(new HashMap<>());
    }
    if (stored.getFailCases() == null) {
      stored.setFailCases(new HashMap<>());
    }
    if (stored.getErrorCases() == null) {
      stored.setErrorCases(new HashMap<>());
    }
    incInto(stored.getCases(), planItem.getCases());
    incInto(stored.getFailCases(), planItem.getFailCases());
    incInto(stored.getErrorCases(), planItem.getErrorCases());
    persist(stored, existing, isNew, now);
    return CONVERTER.dtoFromDao(stored);
  }

  @Override
  public boolean findAndModifyBaseInfo(PlanItemDto result) {
    if (result.getPlanItemId() == null) {
      return false;
    }
    long now = System.currentTimeMillis();
    ReportPlanItemStatisticEntity existing = mapper.selectByPlanItemId(result.getPlanItemId());
    boolean isNew = existing == null;
    ReportPlanItemStatisticCollection stored = loadOrNew(existing);
    stored.setPlanItemId(result.getPlanItemId());
    if (result.getPlanId() != null) {
      stored.setPlanId(result.getPlanId());
    }
    if (result.getOperationId() != null) {
      stored.setOperationId(result.getOperationId());
    }
    if (StringUtils.isNotBlank(result.getOperationName())) {
      stored.setOperationName(result.getOperationName());
    }
    if (StringUtils.isNotBlank(result.getServiceName())) {
      stored.setServiceName(result.getServiceName());
    }
    if (result.getStatus() != null) {
      stored.setStatus(result.getStatus());
    }
    if (result.getReplayStartTime() != null) {
      stored.setReplayStartTime(result.getReplayStartTime());
    }
    if (result.getReplayEndTime() != null) {
      stored.setReplayEndTime(result.getReplayEndTime());
    }
    if (result.getTotalCaseCount() != null) {
      stored.setTotalCaseCount(result.getTotalCaseCount());
    }
    persist(stored, existing, isNew, now);
    return true;
  }

  @Override
  public boolean findAndModifyCaseMap(PlanItemDto result) {
    if (result.getPlanItemId() == null) {
      return false;
    }
    long now = System.currentTimeMillis();
    ReportPlanItemStatisticEntity existing = mapper.selectByPlanItemId(result.getPlanItemId());
    boolean isNew = existing == null;
    ReportPlanItemStatisticCollection stored = loadOrNew(existing);
    stored.setPlanItemId(result.getPlanItemId());
    if (result.getCases() != null) {
      stored.setCases(result.getCases());
    }
    if (result.getFailCases() != null) {
      stored.setFailCases(result.getFailCases());
    }
    if (result.getErrorCases() != null) {
      stored.setErrorCases(result.getErrorCases());
    }
    persist(stored, existing, isNew, now);
    return true;
  }

  @Override
  public List<PlanItemDto> findByPlanIdAndPlanItemId(String planId, String planItemId) {
    if (planId == null && planItemId == null) {
      return new ArrayList<>();
    }
    return mapper.selectByPlanIdAndPlanItemId(planId, planItemId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanItemStatisticCollection.class))
        .filter(Objects::nonNull).map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public PlanItemDto findByPlanItemId(String planItemId) {
    if (planItemId == null) {
      return null;
    }
    ReportPlanItemStatisticEntity entity = mapper.selectByPlanItemId(planItemId);
    if (entity == null) {
      return null;
    }
    ReportPlanItemStatisticCollection stored =
        MysqlJsonSupport.readJson(entity.getDoc(), ReportPlanItemStatisticCollection.class);
    return stored == null ? null : CONVERTER.dtoFromDao(stored);
  }

  @Override
  public List<PlanItemDto> findByPlanIds(List<String> planIds) {
    if (CollectionUtils.isEmpty(planIds)) {
      return new ArrayList<>();
    }
    return mapper.selectByPlanIds(planIds).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanItemStatisticCollection.class))
        .filter(Objects::nonNull).map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<Integer> findStatusesByPlanId(String planId) {
    if (planId == null) {
      return new ArrayList<>();
    }
    return mapper.selectByPlanId(planId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanItemStatisticCollection.class))
        .filter(Objects::nonNull).map(ReportPlanItemStatisticCollection::getStatus)
        .collect(Collectors.toList());
  }

  @Override
  public PlanItemDto changePlanItemStatus(String planItemId, Integer status, Integer totalCaseCount,
      String errorMessage, boolean rerun) {
    if (StringUtils.isEmpty(planItemId)) {
      return null;
    }
    long now = System.currentTimeMillis();
    ReportPlanItemStatisticEntity existing = mapper.selectByPlanItemId(planItemId);
    boolean isNew = existing == null;
    ReportPlanItemStatisticCollection stored = loadOrNew(existing);
    stored.setPlanItemId(planItemId);
    if (status != null) {
      stored.setStatus(status);
      // rerun does not update start time and end time
      if (!rerun) {
        if (Objects.equals(status, ReplayStatusType.RUNNING)) {
          stored.setReplayStartTime(now);
        } else {
          stored.setReplayEndTime(now);
        }
      }
    }
    if (totalCaseCount != null) {
      stored.setTotalCaseCount(totalCaseCount);
    }
    if (StringUtils.isNotEmpty(errorMessage)) {
      stored.setErrorMessage(errorMessage);
    }
    persist(stored, existing, isNew, now);
    return CONVERTER.dtoFromDao(stored);
  }

  @Override
  public boolean deletePlanItemsByPlanId(String planId) {
    return mapper.deleteByPlanId(planId) > 0;
  }

  @Override
  public boolean removeErrorMsg(List<String> planItemIds) {
    if (CollectionUtils.isEmpty(planItemIds)) {
      return true;
    }
    long now = System.currentTimeMillis();
    List<ReportPlanItemStatisticEntity> rows = mapper.selectByPlanItemIds(planItemIds);
    for (ReportPlanItemStatisticEntity row : rows) {
      ReportPlanItemStatisticCollection stored =
          MysqlJsonSupport.readJson(row.getDoc(), ReportPlanItemStatisticCollection.class);
      if (stored == null) {
        continue;
      }
      stored.setErrorMessage(null);
      row.setDoc(MysqlJsonSupport.writeJson(stored));
      row.setDataChangeUpdateTime(now);
      mapper.updateById(row);
    }
    return rows.size() == planItemIds.size();
  }

  @Override
  public boolean deletePlanItemsByPlanItemIds(List<String> planItemIds) {
    if (CollectionUtils.isEmpty(planItemIds)) {
      return false;
    }
    return mapper.deleteByPlanItemIds(planItemIds) > 0;
  }

  private ReportPlanItemStatisticCollection loadOrNew(ReportPlanItemStatisticEntity existing) {
    if (existing == null) {
      return new ReportPlanItemStatisticCollection();
    }
    ReportPlanItemStatisticCollection stored =
        MysqlJsonSupport.readJson(existing.getDoc(), ReportPlanItemStatisticCollection.class);
    return stored == null ? new ReportPlanItemStatisticCollection() : stored;
  }

  private void incInto(Map<String, Integer> target, Map<String, Integer> delta) {
    if (delta == null) {
      return;
    }
    for (Map.Entry<String, Integer> entry : delta.entrySet()) {
      Integer value = entry.getValue() == null ? 0 : entry.getValue();
      target.merge(entry.getKey(), value, Integer::sum);
    }
  }

  private void persist(ReportPlanItemStatisticCollection stored,
      ReportPlanItemStatisticEntity existing, boolean isNew, long now) {
    ReportPlanItemStatisticEntity entity = isNew ? new ReportPlanItemStatisticEntity() : existing;
    if (isNew) {
      entity.setId(MysqlJsonSupport.newId());
      entity.setDataChangeCreateTime(now);
    }
    entity.setPlanItemId(stored.getPlanItemId());
    entity.setPlanId(stored.getPlanId());
    entity.setDoc(MysqlJsonSupport.writeJson(stored));
    entity.setDataChangeUpdateTime(now);
    if (isNew) {
      mapper.insert(entity);
    } else {
      mapper.updateById(entity);
    }
  }
}
