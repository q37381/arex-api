package com.arextest.web.core.repository.mysql;

import com.arextest.web.common.LogUtils;
import com.arextest.web.core.repository.mongo.ReplayCompareResultRepositoryImpl;
import com.arextest.web.model.contract.contracts.QueryReplayCaseRequestType;
import com.arextest.web.model.dao.mongodb.ReplayCompareResultCollection;
import com.arextest.web.model.dao.mongodb.entity.MsgInfoDao;
import com.arextest.web.model.dto.CompareResultDto;
import com.arextest.web.model.mapper.CompareResultMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ReplayCompareResultRepositoryImpl}. This repo is
 * injected by <b>concrete type</b> (e.g. {@code MsgShowService} and
 * {@code QueryResponseTypeStatisticService} declare a
 * {@code ReplayCompareResultRepositoryImpl} field), so the mysql bean
 * <b>extends</b> the mongo impl and overrides every method - keeping the
 * concrete type injectable while routing all persistence to mysql. The parent's
 * {@code MongoTemplate} field is {@code @Autowired(required = false)} so this
 * bean can be built without a MongoTemplate in mysql mode (never dereferenced
 * because every method is overridden).
 *
 * <p>The {@code replay_compare_result} table is owned and written by
 * arex-schedule as a <b>flat</b> relational table (no whole-document JSON
 * column); arex-api only reads it and updates {@code diffResultCode}. Rows are
 * bridged flat-row -&gt; {@link ReplayCompareResultCollection} -&gt;
 * {@link CompareResultDto} exactly like the schedule side, so the compressed
 * message payloads are decompressed by {@code CompareResultMapper.dtoFromDao}
 * as in the mongo edition. Mongo aggregations (group by caseId, per-category
 * latest, pair OR-filters) become GROUP BY / ORDER BY / LIMIT SQL, and the
 * mongo {@code baseMsg}/{@code testMsg}/{@code logs} projections are reproduced
 * with {@code LIGHT_COLUMNS} or by nulling the payload before conversion.
 */
@Slf4j
@Repository
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ReplayCompareResultMysqlRepository extends ReplayCompareResultRepositoryImpl {

  private static final CompareResultMapper CONVERTER = CompareResultMapper.INSTANCE;

  private final ReplayCompareResultMapper mapper;

  @Autowired
  public ReplayCompareResultMysqlRepository(ReplayCompareResultMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public boolean updateResults(List<CompareResultDto> results) {
    if (CollectionUtils.isEmpty(results)) {
      return true;
    }
    try {
      for (CompareResultDto compareResultDto : results) {
        mapper.updateDiffResultCodeById(compareResultDto.getId(),
            compareResultDto.getDiffResultCode());
      }
    } catch (Exception e) {
      LogUtils.error(LOGGER, "updateResults failed! list:{}", results, e);
      return false;
    }
    return true;
  }

  @Override
  public Long countWithDistinct(String planItemId, Integer diffResultCode, String keyword) {
    if (diffResultCode == null) {
      return mapper.countDistinctCaseId(planItemId, keyword);
    }
    return mapper.countCaseIdWithMaxDiffCode(planItemId, keyword, diffResultCode);
  }

  @Override
  public List<CompareResultDto> findResultWithoutMsg(String planItemId) {
    if (StringUtils.isEmpty(planItemId)) {
      return Collections.emptyList();
    }
    return mapper.selectLightByPlanItemId(planItemId).stream()
        .map(ReplayCompareResultMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<CompareResultDto> findResultWithoutMsg(QueryReplayCaseRequestType request) {
    int limit = 5;
    if (request.getPageSize() != null) {
      limit = Integer.min(request.getPageSize(), limit);
    }
    int offset = 0;
    if (request.getPageIndex() != null && request.getPageIndex() > 0) {
      offset = (request.getPageIndex() - 1) * limit;
    }
    List<CompareResultDto> results = mapper.aggregateCaseDiff(request.getPlanItemId(),
        request.getKeyWord(), request.getDiffResultCode(), offset, limit);
    return results == null ? Collections.emptyList() : results;
  }

  @Override
  public Pair<List<CompareResultDto>, Long> queryCompareResultByPage(String planId,
      Integer pageSize, Integer pageIndex) {
    long totalCount = mapper.countByPlanId(planId);
    int offset = pageIndex * pageSize;
    List<CompareResultDto> dtos = mapper.selectByPlanIdPaged(planId, offset, pageSize).stream()
        .map(ReplayCompareResultMysqlRepository::toCollection)
        .peek(collection -> {
          // mongo projection excluded baseMsg / testMsg for this paged query
          collection.setBaseMsg(null);
          collection.setTestMsg(null);
        })
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
    return new MutablePair<>(dtos, totalCount);
  }

  @Override
  public Pair<List<CompareResultDto>, Long> queryAllDiffMsgByPage(String planItemId,
      String recordId, List<Integer> diffResultCodeList, Integer pageSize, Integer pageIndex,
      Boolean needTotal) {
    long totalCount = -1L;
    if (Boolean.TRUE.equals(needTotal)) {
      totalCount = mapper.countDiffMsg(planItemId, recordId, diffResultCodeList);
    }
    int offset = pageIndex * pageSize;
    List<CompareResultDto> dtos =
        mapper.selectDiffMsgPage(planItemId, recordId, diffResultCodeList, offset, pageSize)
            .stream().map(ReplayCompareResultMysqlRepository::toCollection)
            .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
    return new MutablePair<>(dtos, totalCount);
  }

  @Override
  public CompareResultDto queryCompareResultsById(String objectId) {
    ReplayCompareResultEntity entity = mapper.selectById(objectId);
    if (entity == null) {
      return null;
    }
    return CONVERTER.dtoFromDao(toCollection(entity));
  }

  @Override
  public List<CompareResultDto> queryCompareResultsByRecordId(String planItemId, String recordId) {
    return mapper.selectByPlanItemAndRecord(planItemId, recordId).stream()
        .map(ReplayCompareResultMysqlRepository::toCollection).map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public boolean deleteCompareResultsByPlanId(String planId) {
    return mapper.deleteByPlanId(planId) > 0;
  }

  @Override
  public int queryCompareResultCountByPlanId(String planId) {
    return mapper.countDistinctRecordIdByPlanId(planId);
  }

  @Override
  public List<CompareResultDto> queryCompareResults(String planId, List<String> planItemIdList,
      List<String> recordIdList, List<Integer> diffResultCodeList, List<String> showFields) {
    // showFields was a mongo projection hint; the flat row is returned in full
    return mapper.selectByPlanIdAndLists(planId, planItemIdList, recordIdList, diffResultCodeList)
        .stream().map(ReplayCompareResultMysqlRepository::toCollection).map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<CompareResultDto> queryCompareResults(List<String> planItemIdList,
      List<String> recordIdList) {
    if (CollectionUtils.isEmpty(planItemIdList) || CollectionUtils.isEmpty(recordIdList)) {
      return Collections.emptyList();
    }
    List<Map<String, String>> pairs = new ArrayList<>(planItemIdList.size());
    for (int i = 0; i < planItemIdList.size(); i++) {
      Map<String, String> pair = new HashMap<>(2);
      pair.put("planItemId", planItemIdList.get(i));
      pair.put("recordId", recordIdList.get(i));
      pairs.add(pair);
    }
    return mapper.selectByPlanItemRecordPairs(pairs).stream()
        .map(ReplayCompareResultMysqlRepository::toCollection).map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public List<CompareResultDto> queryLatestCompareResultByType(String operationId,
      Set<String> operationTypes, int limit) {
    if (CollectionUtils.isEmpty(operationTypes)) {
      return Collections.emptyList();
    }
    List<ReplayCompareResultEntity> rows = new ArrayList<>();
    for (String operationType : operationTypes) {
      rows.addAll(mapper.selectByOperationIdAndCategory(operationId, operationType, limit));
    }
    return rows.stream().map(ReplayCompareResultMysqlRepository::toCollection)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<CompareResultDto> queryLatestCompareResultForEachType(String operationId, int limit) {
    List<String> categoryNames = mapper.selectDistinctCategoryByOperationId(operationId);
    return queryLatestCompareResultByType(operationId, new HashSet<>(categoryNames), limit);
  }

  @Override
  public Map<String, List<CompareResultDto>> queryLatestCompareResultMap(String operationId,
      List<String> operationNames, List<String> operationTypes) {
    if (CollectionUtils.isEmpty(operationNames) || CollectionUtils.isEmpty(operationTypes)) {
      return Collections.emptyMap();
    }
    List<Map<String, String>> pairs = new ArrayList<>(operationNames.size());
    for (int i = 0; i < operationNames.size(); i++) {
      Map<String, String> pair = new HashMap<>(2);
      pair.put("operationName", operationNames.get(i));
      pair.put("categoryName", operationTypes.get(i));
      pairs.add(pair);
    }
    return mapper.selectByOperationIdAndNameTypePairs(operationId, pairs).stream()
        .map(ReplayCompareResultMysqlRepository::toCollection).map(CONVERTER::dtoFromDao)
        .collect(Collectors.groupingBy(CompareResultDto::getOperationName));
  }

  private static ReplayCompareResultCollection toCollection(ReplayCompareResultEntity entity) {
    ReplayCompareResultCollection collection = new ReplayCompareResultCollection();
    collection.setId(entity.getId());
    collection.setPlanId(entity.getPlanId());
    collection.setPlanItemId(entity.getPlanItemId());
    collection.setCaseId(entity.getCaseId());
    collection.setOperationId(entity.getOperationId());
    collection.setServiceName(entity.getServiceName());
    collection.setCategoryName(entity.getCategoryName());
    collection.setOperationName(entity.getOperationName());
    collection.setReplayId(entity.getReplayId());
    collection.setRecordId(entity.getRecordId());
    collection.setRecordTime(entity.getRecordTime() == null ? 0L : entity.getRecordTime());
    collection.setReplayTime(entity.getReplayTime() == null ? 0L : entity.getReplayTime());
    collection.setInstanceId(entity.getInstanceId());
    collection.setBaseMsg(entity.getBaseMsg());
    collection.setTestMsg(entity.getTestMsg());
    collection.setLogs(entity.getLogs());
    collection.setIgnore(entity.getIgnore());
    collection.setDiffResultCode(
        entity.getDiffResultCode() == null ? 0 : entity.getDiffResultCode());
    collection.setDataCreateTime(MysqlJsonSupport.toDate(entity.getDataCreateTime()));
    collection.setMsgInfo(MysqlJsonSupport.readJson(entity.getMsgInfo(), MsgInfoDao.class));
    collection.setDataChangeCreateTime(entity.getDataChangeCreateTime());
    collection.setDataChangeUpdateTime(entity.getDataChangeUpdateTime());
    // dataChangeCreateDate is not persisted by the schedule-owned table; derive
    // it from dataChangeCreateTime so downstream date readers stay non-null.
    collection.setDataChangeCreateDate(MysqlJsonSupport.toDate(entity.getDataChangeCreateTime()));
    return collection;
  }
}
