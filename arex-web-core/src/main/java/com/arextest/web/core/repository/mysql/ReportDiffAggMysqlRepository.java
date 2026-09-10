package com.arextest.web.core.repository.mysql;

import com.arextest.web.common.LogUtils;
import com.arextest.web.core.repository.ReportDiffAggStatisticRepository;
import com.arextest.web.model.dao.mongodb.ReportDiffAggStatisticCollection;
import com.arextest.web.model.dao.mongodb.entity.SceneDetail;
import com.arextest.web.model.dto.DiffAggDto;
import com.arextest.web.model.dto.DifferenceDto;
import com.arextest.web.model.dto.SceneDetailDto;
import com.arextest.web.model.dto.SceneDto;
import com.arextest.web.model.mapper.DiffAggMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ReportDiffAggStatisticRepositoryImpl}. The mongo
 * collection nests two map levels ({@code diffCaseCounts}, {@code differences})
 * that are mutated with atomic {@code inc}/{@code set} inside a
 * {@code findAndModify(upsert)}; here the whole document is stored as JSON in
 * {@code doc} and those mutations are reproduced with a read-modify-write keyed
 * on the promoted lookup columns (planItemId, categoryName, operationName) using
 * {@code <=>} null-safe equality. planId / operationId follow mongo's
 * {@code setOnInsert} semantics: they are written only when the row is created.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ReportDiffAggMysqlRepository implements ReportDiffAggStatisticRepository {

  private static final DiffAggMapper CONVERTER = DiffAggMapper.INSTANCE;
  private static final String EMPTY_NODE = "%empty%";

  private final ReportDiffAggMapper mapper;

  @Override
  public DiffAggDto updateDiffScenes(DiffAggDto dto) {
    if (dto == null) {
      return null;
    }
    long now = System.currentTimeMillis();
    ReportDiffAggEntity existing = mapper.selectByItemCategoryOperation(dto.getPlanItemId(),
        dto.getCategoryName(), dto.getOperationName());
    boolean isNew = existing == null;
    ReportDiffAggStatisticCollection stored;
    if (isNew) {
      stored = new ReportDiffAggStatisticCollection();
      // mongo copies the equality query fields into the upserted document
      stored.setPlanItemId(dto.getPlanItemId());
      stored.setCategoryName(dto.getCategoryName());
      stored.setOperationName(dto.getOperationName());
      // setOnInsert only: planId / operationId are written on creation
      stored.setPlanId(dto.getPlanId());
      stored.setOperationId(dto.getOperationId());
      stored.setDiffCaseCounts(new HashMap<>());
      stored.setDifferences(new HashMap<>());
    } else {
      stored = MysqlJsonSupport.readJson(existing.getDoc(), ReportDiffAggStatisticCollection.class);
      if (stored == null) {
        stored = new ReportDiffAggStatisticCollection();
        stored.setPlanItemId(dto.getPlanItemId());
        stored.setCategoryName(dto.getCategoryName());
        stored.setOperationName(dto.getOperationName());
        stored.setPlanId(existing.getPlanId());
        stored.setDiffCaseCounts(new HashMap<>());
        stored.setDifferences(new HashMap<>());
      }
    }
    if (stored.getDiffCaseCounts() == null) {
      stored.setDiffCaseCounts(new HashMap<>());
    }
    if (stored.getDifferences() == null) {
      stored.setDifferences(new HashMap<>());
    }

    // inc diffCaseCounts.<key>
    if (dto.getDiffCaseCounts() != null) {
      for (Map.Entry<String, Integer> diffCounts : dto.getDiffCaseCounts().entrySet()) {
        String difSceneKey = StringUtils.isEmpty(diffCounts.getKey()) ? EMPTY_NODE
            : diffCounts.getKey();
        Integer value = diffCounts.getValue() == null ? 0 : diffCounts.getValue();
        stored.getDiffCaseCounts().merge(difSceneKey, value, Integer::sum);
      }
    }

    // set compareResultId / logIndexes, inc sceneCount on differences.<dif>.<scene>
    if (dto.getDifferences() != null) {
      for (Map.Entry<String, Map<String, SceneDetailDto>> diffScene : dto.getDifferences()
          .entrySet()) {
        if (diffScene.getValue() == null) {
          continue;
        }
        String difSceneKey = StringUtils.isEmpty(diffScene.getKey()) ? EMPTY_NODE
            : diffScene.getKey();
        Map<String, SceneDetail> sceneMap =
            stored.getDifferences().computeIfAbsent(difSceneKey, k -> new HashMap<>());
        for (Map.Entry<String, SceneDetailDto> scene : diffScene.getValue().entrySet()) {
          SceneDetailDto detailDto = scene.getValue();
          if (detailDto == null) {
            continue;
          }
          String sceneKey = StringUtils.isEmpty(scene.getKey()) ? EMPTY_NODE : scene.getKey();
          SceneDetail detail = sceneMap.computeIfAbsent(sceneKey, k -> new SceneDetail());
          detail.setCompareResultId(detailDto.getCompareResultId());
          detail.setLogIndexes(detailDto.getLogIndexes());
          int base = detail.getSceneCount() == null ? 0 : detail.getSceneCount();
          int inc = detailDto.getSceneCount() == null ? 0 : detailDto.getSceneCount();
          detail.setSceneCount(base + inc);
        }
      }
    }

    ReportDiffAggEntity entity = isNew ? new ReportDiffAggEntity() : existing;
    if (isNew) {
      entity.setId(MysqlJsonSupport.newId());
      entity.setDataChangeCreateTime(now);
    }
    entity.setPlanId(stored.getPlanId());
    entity.setPlanItemId(stored.getPlanItemId());
    entity.setCategoryName(stored.getCategoryName());
    entity.setOperationName(stored.getOperationName());
    entity.setDoc(MysqlJsonSupport.writeJson(stored));
    entity.setDataChangeUpdateTime(now);
    if (isNew) {
      mapper.insert(entity);
    } else {
      mapper.updateById(entity);
    }
    return CONVERTER.dtoFromDao(stored);
  }

  @Override
  public List<DifferenceDto> queryDifferences(String planItemId, String categoryName,
      String operationName) {
    List<DifferenceDto> differenceDtos = new ArrayList<>();
    ReportDiffAggStatisticCollection dao = load(planItemId, categoryName, operationName);
    if (dao == null) {
      return differenceDtos;
    }
    Map<String, Integer> diffCaseCounts = dao.getDiffCaseCounts();
    if (diffCaseCounts == null || dao.getDifferences() == null) {
      return differenceDtos;
    }
    dao.getDifferences().forEach((k, v) -> {
      DifferenceDto dto = new DifferenceDto();
      dto.setDifferenceName(k);
      dto.setSceneCount(v == null ? 0 : v.size());
      if (diffCaseCounts.containsKey(k)) {
        dto.setCaseCount(diffCaseCounts.get(k));
      } else {
        LogUtils.error(LOGGER, "case count should not be zero");
        dto.setCaseCount(0);
      }
      differenceDtos.add(dto);
    });
    differenceDtos.sort(Comparator.comparing(DifferenceDto::getCaseCount).reversed());
    return differenceDtos;
  }

  @Override
  public List<SceneDto> queryScenesByDifference(String planItemId, String categoryName,
      String operationName, String diffName) {
    List<SceneDto> scenes = new ArrayList<>();
    ReportDiffAggStatisticCollection dao = load(planItemId, categoryName, operationName);
    if (dao == null || dao.getDifferences() == null
        || !dao.getDifferences().containsKey(diffName)) {
      return scenes;
    }
    Map<String, SceneDetail> sceneMap = dao.getDifferences().get(diffName);
    if (sceneMap == null) {
      return scenes;
    }
    sceneMap.forEach((k, v) -> {
      SceneDto sceneDto = new SceneDto();
      sceneDto.setSceneName(k);
      sceneDto.setCompareResultId(v.getCompareResultId());
      sceneDto.setLogIndexes(v.getLogIndexes());
      scenes.add(sceneDto);
    });
    return scenes;
  }

  @Override
  public boolean deleteDiffAggByPlanId(String planId) {
    return mapper.deleteByPlanId(planId) > 0;
  }

  private ReportDiffAggStatisticCollection load(String planItemId, String categoryName,
      String operationName) {
    ReportDiffAggEntity entity = mapper.selectByItemCategoryOperation(planItemId, categoryName,
        operationName);
    if (entity == null) {
      return null;
    }
    return MysqlJsonSupport.readJson(entity.getDoc(), ReportDiffAggStatisticCollection.class);
  }
}
