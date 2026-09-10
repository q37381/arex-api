package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.mongo.ReportPlanStatisticRepositoryImpl;
import com.arextest.web.model.contract.contracts.QueryPlanStatisticsRequestType;
import com.arextest.web.model.dao.mongodb.ReportPlanStatisticCollection;
import com.arextest.web.model.dto.LatestDailySuccessPlanIdDto;
import com.arextest.web.model.dto.ReportPlanStatisticDto;
import com.arextest.web.model.enums.ReplayStatusType;
import com.arextest.web.model.mapper.PlanMapper;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ReportPlanStatisticRepositoryImpl}. Injected by
 * <b>concrete type</b> (e.g. {@code ReplayInfoService}, {@code
 * QueryPlanStatisticsService}), so the mysql bean <b>extends</b> the mongo impl
 * and overrides every method that touches {@code MongoTemplate}; the parent's
 * field is {@code @Autowired(required = false)} so this bean builds without a
 * MongoTemplate in mysql mode.
 *
 * <p>Simple lookups / counts / paging run in SQL over the promoted columns. The
 * two mongo aggregation pipelines take <b>dynamic field names</b> (rangeField,
 * matchField, orderField, groupField), which cannot be expressed as fixed SQL,
 * so they are reproduced in memory: candidate rows are loaded (narrowed by the
 * dataChangeCreateTime column when that is the range field), then matched,
 * sorted, grouped-first and projected exactly like the pipeline.
 */
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ReportPlanStatisticMysqlRepository extends ReportPlanStatisticRepositoryImpl {

  private static final PlanMapper CONVERTER = PlanMapper.INSTANCE;
  private static final String CREATE_TIME = "dataChangeCreateTime";
  private static final DateTimeFormatter DAY_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.ofHours(8));

  private final ReportPlanStatisticMapper mapper;

  @Autowired
  public ReportPlanStatisticMysqlRepository(ReportPlanStatisticMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public List<ReportPlanStatisticDto> findByDataCreateTimeBetween(Date startTime, Date endTime) {
    long start = startTime == null ? Long.MIN_VALUE : startTime.getTime();
    long end = endTime == null ? Long.MAX_VALUE : endTime.getTime();
    return mapper.selectByDataCreateTimeBetween(start, end).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanStatisticCollection.class))
        .filter(Objects::nonNull).map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public ReportPlanStatisticDto findByPlanId(String planId) {
    if (planId == null) {
      return null;
    }
    ReportPlanStatisticEntity entity = mapper.selectByPlanId(planId);
    if (entity == null) {
      return null;
    }
    ReportPlanStatisticCollection stored =
        MysqlJsonSupport.readJson(entity.getDoc(), ReportPlanStatisticCollection.class);
    return stored == null ? null : CONVERTER.dtoFromDao(stored);
  }

  @Override
  public boolean findAndModifyBaseInfo(ReportPlanStatisticDto result) {
    if (result.getPlanId() == null) {
      return false;
    }
    long now = System.currentTimeMillis();
    ReportPlanStatisticEntity existing = mapper.selectByPlanId(result.getPlanId());
    boolean isNew = existing == null;
    ReportPlanStatisticCollection stored = loadOrNew(existing);
    if (isNew) {
      stored.setPlanId(result.getPlanId());
    }
    if (result.getCaseStartTime() != null) {
      stored.setCaseStartTime(result.getCaseStartTime());
    }
    if (result.getCaseEndTime() != null) {
      stored.setCaseEndTime(result.getCaseEndTime());
    }
    if (!StringUtils.isEmpty(result.getPlanName())) {
      stored.setPlanName(result.getPlanName());
    }
    if (result.getStatus() != null) {
      stored.setStatus(result.getStatus());
    }
    if (!StringUtils.isEmpty(result.getAppId())) {
      stored.setAppId(result.getAppId());
    }
    if (!StringUtils.isEmpty(result.getAppName())) {
      stored.setAppName(result.getAppName());
    }
    if (!StringUtils.isEmpty(result.getCreator())) {
      stored.setCreator(result.getCreator());
    }
    if (result.getTargetImageId() != null) {
      stored.setTargetImageId(result.getTargetImageId());
    }
    if (!StringUtils.isEmpty(result.getTargetImageName())) {
      stored.setTargetImageName(result.getTargetImageName());
    }
    if (result.getCaseSourceType() != null) {
      stored.setCaseSourceType(result.getCaseSourceType());
    }
    if (!StringUtils.isEmpty(result.getSourceEnv())) {
      stored.setSourceEnv(result.getSourceEnv());
    }
    if (!StringUtils.isEmpty(result.getTargetEnv())) {
      stored.setTargetEnv(result.getTargetEnv());
    }
    if (!StringUtils.isEmpty(result.getSourceHost())) {
      stored.setSourceHost(result.getSourceHost());
    }
    if (!StringUtils.isEmpty(result.getTargetHost())) {
      stored.setTargetHost(result.getTargetHost());
    }
    if (!StringUtils.isEmpty(result.getCoreVersion())) {
      stored.setCoreVersion(result.getCoreVersion());
    }
    if (!StringUtils.isEmpty(result.getExtVersion())) {
      stored.setExtVersion(result.getExtVersion());
    }
    if (!StringUtils.isEmpty(result.getCaseRecordVersion())) {
      stored.setCaseRecordVersion(result.getCaseRecordVersion());
    }
    if (result.getTotalCaseCount() != null) {
      stored.setTotalCaseCount(result.getTotalCaseCount());
    }
    if (result.getReplayStartTime() != null) {
      stored.setReplayStartTime(result.getReplayStartTime());
    }
    if (result.getReplayEndTime() != null) {
      stored.setReplayEndTime(result.getReplayEndTime());
    }
    if (MapUtils.isNotEmpty(result.getCustomTags())) {
      stored.setCustomTags(result.getCustomTags());
    }
    if (MapUtils.isNotEmpty(result.getCaseTags())) {
      stored.setCaseTags(result.getCaseTags());
    }
    persist(stored, existing, isNew, now);
    return true;
  }

  @Override
  public Pair<List<ReportPlanStatisticDto>, Long> pageQueryPlanStatistic(
      QueryPlanStatisticsRequestType request) {
    String planId = request.getPlanId();
    String appId = StringUtils.isEmpty(request.getAppId()) ? null : request.getAppId();
    String imageId = StringUtils.isEmpty(request.getImageId()) ? null : request.getImageId();
    Long totalCount = -1L;
    if (Boolean.TRUE.equals(request.getNeedTotal())) {
      totalCount = mapper.countPage(planId, appId, imageId);
    }
    int pageIndex = request.getPageIndex() == null ? 1 : request.getPageIndex();
    int pageSize = request.getPageSize() == null ? 0 : request.getPageSize();
    int offset = pageIndex > 0 ? (pageIndex - 1) * pageSize : 0;
    List<ReportPlanStatisticDto> result =
        mapper.selectPage(planId, appId, imageId, offset, pageSize).stream()
            .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanStatisticCollection.class))
            .filter(Objects::nonNull).map(CONVERTER::dtoFromDao).collect(Collectors.toList());
    return new MutablePair<>(result, totalCount);
  }

  @Override
  public Long findReplayCount() {
    return mapper.countAll();
  }

  @Override
  public Long findReplayCountByAppId(String appId) {
    return mapper.countByAppId(appId);
  }

  @Override
  public List<ReportPlanStatisticDto> findLatestSuccessPlanId(String rangeField, Long startTime,
      Long endTime, String matchField, Integer matchValue, String groupField, String orderField,
      boolean desc) {
    List<ReportPlanStatisticDto> dtos = loadForAggregation(rangeField, startTime, endTime);
    if (!StringUtils.isEmpty(rangeField)) {
      dtos = dtos.stream().filter(d -> inRange(getLong(d, rangeField), startTime, endTime))
          .collect(Collectors.toList());
    }
    if (!StringUtils.isEmpty(matchField)) {
      dtos = dtos.stream().filter(d -> Objects.equals(getField(d, matchField), matchValue))
          .collect(Collectors.toList());
    }
    sortByField(dtos, orderField, desc);
    // group by (appId, appName), keep the first document in sort order
    Map<String, ReportPlanStatisticDto> grouped = new LinkedHashMap<>();
    for (ReportPlanStatisticDto d : dtos) {
      grouped.putIfAbsent(d.getAppId() + "\u0001" + d.getAppName(), d);
    }
    List<ReportPlanStatisticDto> result = new ArrayList<>();
    for (ReportPlanStatisticDto d : grouped.values()) {
      ReportPlanStatisticDto out = new ReportPlanStatisticDto();
      out.setAppId(d.getAppId());
      out.setAppName(d.getAppName());
      out.setPlanId(d.getPlanId());
      out.setDataChangeCreateTime(d.getDataChangeCreateTime());
      result.add(out);
    }
    return result;
  }

  @Override
  public List<LatestDailySuccessPlanIdDto> findLatestDailySuccessPlanId(String rangeField,
      Long startTime, Long endTime, List<MutablePair<Object, Object>> matches, String groupField,
      String timeDate, String orderField, boolean desc) {
    List<ReportPlanStatisticDto> dtos = loadForAggregation(rangeField, startTime, endTime);
    if (!StringUtils.isEmpty(rangeField)) {
      dtos = dtos.stream().filter(d -> inRange(getLong(d, rangeField), startTime, endTime))
          .collect(Collectors.toList());
    }
    if (matches != null) {
      for (MutablePair<Object, Object> match : matches) {
        String field = match.getLeft() == null ? null : String.valueOf(match.getLeft());
        if (StringUtils.isEmpty(field)) {
          continue;
        }
        Object value = match.getRight();
        dtos = dtos.stream().filter(d -> Objects.equals(getField(d, field), value))
            .collect(Collectors.toList());
      }
    }
    sortByField(dtos, orderField, desc);
    // group by (day, groupField), keep the first document in sort order
    Map<String, LatestDailySuccessPlanIdDto> grouped = new LinkedHashMap<>();
    for (ReportPlanStatisticDto d : dtos) {
      Long ct = d.getDataChangeCreateTime();
      String dateTime = ct == null ? null : DAY_FORMATTER.format(Instant.ofEpochMilli(ct));
      Object groupValue = StringUtils.isEmpty(groupField) ? null : getField(d, groupField);
      String groupStr = groupValue == null ? null : String.valueOf(groupValue);
      String key = dateTime + "\u0001" + groupStr;
      if (!grouped.containsKey(key)) {
        LatestDailySuccessPlanIdDto out = new LatestDailySuccessPlanIdDto();
        out.setDateTime(dateTime);
        out.setAppId(groupStr);
        out.setPlanId(d.getPlanId());
        out.setDataChangeCreateTime(ct);
        grouped.put(key, out);
      }
    }
    return new ArrayList<>(grouped.values());
  }

  @Override
  public ReportPlanStatisticDto changePlanStatus(String planId, Integer status,
      Integer totalCaseCount, String errorMessage, Boolean rerun) {
    if (StringUtils.isEmpty(planId)) {
      return null;
    }
    long now = System.currentTimeMillis();
    ReportPlanStatisticEntity existing = mapper.selectByPlanId(planId);
    boolean isNew = existing == null;
    ReportPlanStatisticCollection stored = loadOrNew(existing);
    if (isNew) {
      stored.setPlanId(planId);
    }
    if (status != null) {
      stored.setStatus(status);
      if (Objects.equals(status, ReplayStatusType.RERUNNING)) {
        stored.setLastRerunStartTime(now);
      }
    }
    if (totalCaseCount != null) {
      stored.setTotalCaseCount(totalCaseCount);
    }
    if (errorMessage != null) {
      stored.setErrorMessage(errorMessage);
    }
    if (rerun != null && !rerun) {
      stored.setReplayEndTime(now);
    }
    persist(stored, existing, isNew, now);
    return CONVERTER.dtoFromDao(stored);
  }

  @Override
  public boolean deletePlan(String planId) {
    return mapper.deleteByPlanId(planId) > 0;
  }

  @Override
  public boolean removeErrorMsg(String planId) {
    ReportPlanStatisticEntity existing = mapper.selectByPlanId(planId);
    if (existing == null) {
      return false;
    }
    ReportPlanStatisticCollection stored =
        MysqlJsonSupport.readJson(existing.getDoc(), ReportPlanStatisticCollection.class);
    if (stored == null) {
      return false;
    }
    stored.setErrorMessage(null);
    long now = System.currentTimeMillis();
    stored.setDataChangeUpdateTime(now);
    existing.setDoc(MysqlJsonSupport.writeJson(stored));
    existing.setDataChangeUpdateTime(now);
    mapper.updateById(existing);
    return true;
  }

  private List<ReportPlanStatisticDto> loadForAggregation(String rangeField, Long startTime,
      Long endTime) {
    List<ReportPlanStatisticEntity> rows;
    if (CREATE_TIME.equals(rangeField) && startTime != null && endTime != null) {
      rows = mapper.selectByDataCreateTimeBetween(startTime, endTime);
    } else {
      rows = mapper.selectAll();
    }
    return rows.stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReportPlanStatisticCollection.class))
        .filter(Objects::nonNull).map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  private ReportPlanStatisticCollection loadOrNew(ReportPlanStatisticEntity existing) {
    if (existing == null) {
      return new ReportPlanStatisticCollection();
    }
    ReportPlanStatisticCollection stored =
        MysqlJsonSupport.readJson(existing.getDoc(), ReportPlanStatisticCollection.class);
    return stored == null ? new ReportPlanStatisticCollection() : stored;
  }

  private void persist(ReportPlanStatisticCollection stored, ReportPlanStatisticEntity existing,
      boolean isNew, long now) {
    ReportPlanStatisticEntity entity = isNew ? new ReportPlanStatisticEntity() : existing;
    if (isNew) {
      String id = MysqlJsonSupport.newId();
      stored.setId(id);
      stored.setDataChangeCreateTime(now);
      entity.setId(id);
    }
    stored.setDataChangeUpdateTime(now);
    entity.setPlanId(stored.getPlanId());
    entity.setAppId(stored.getAppId());
    entity.setTargetImageId(stored.getTargetImageId());
    entity.setDoc(MysqlJsonSupport.writeJson(stored));
    entity.setDataChangeCreateTime(stored.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(now);
    if (isNew) {
      mapper.insert(entity);
    } else {
      mapper.updateById(entity);
    }
  }

  private boolean inRange(Long value, Long start, Long end) {
    if (value == null) {
      return false;
    }
    if (start != null && value < start) {
      return false;
    }
    return end == null || value <= end;
  }

  private Long getLong(Object bean, String fieldName) {
    Object value = getField(bean, fieldName);
    return value instanceof Number ? ((Number) value).longValue() : null;
  }

  private void sortByField(List<ReportPlanStatisticDto> list, String orderField, boolean desc) {
    if (StringUtils.isEmpty(orderField)) {
      return;
    }
    Comparator<ReportPlanStatisticDto> comparator =
        (a, b) -> compareValues(getField(a, orderField), getField(b, orderField));
    if (desc) {
      comparator = comparator.reversed();
    }
    list.sort(comparator);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private int compareValues(Object a, Object b) {
    if (a == null && b == null) {
      return 0;
    }
    if (a == null) {
      return -1;
    }
    if (b == null) {
      return 1;
    }
    if (a instanceof Comparable && b instanceof Comparable) {
      return ((Comparable) a).compareTo(b);
    }
    return 0;
  }

  private Object getField(Object bean, String fieldName) {
    if (bean == null || StringUtils.isEmpty(fieldName)) {
      return null;
    }
    Class<?> clazz = bean.getClass();
    while (clazz != null) {
      try {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(bean);
      } catch (NoSuchFieldException e) {
        clazz = clazz.getSuperclass();
      } catch (IllegalAccessException e) {
        return null;
      }
    }
    return null;
  }
}
