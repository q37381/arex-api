package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.SceneInfoRepository;
import com.arextest.web.model.dao.mongodb.iosummary.SceneInfoCollection;
import com.arextest.web.model.dao.mongodb.iosummary.SubSceneInfoDao;
import com.arextest.web.model.dto.iosummary.SceneInfo;
import com.arextest.web.model.dto.iosummary.SubSceneInfo;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code SceneInfoRepositoryImpl}. The nested sub-scene map is
 * stored as a whole document, so mongo's atomic {@code inc} / dynamic
 * {@code subSceneInfoMap.<groupKey>.*} updates in {@code save(SceneInfo)} are
 * reproduced with a read-modify-write of the JSON document. The mapstruct
 * converter shares the simple name {@code SceneInfoMapper} with the MyBatis
 * mapper, so it is referenced by its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class SceneInfoMysqlRepository implements SceneInfoRepository {

  private static final com.arextest.web.model.mapper.SceneInfoMapper CONVERTER =
      com.arextest.web.model.mapper.SceneInfoMapper.INSTANCE;

  private final SceneInfoMapper mapper;

  @Override
  public boolean save(List<SceneInfo> sceneInfos) {
    if (CollectionUtils.isEmpty(sceneInfos)) {
      return false;
    }
    long now = System.currentTimeMillis();
    for (SceneInfo sceneInfo : sceneInfos) {
      SceneInfoCollection dao = CONVERTER.daoFromDto(sceneInfo);
      dao.setId(MysqlJsonSupport.newId());
      dao.setDataChangeCreateTime(now);
      dao.setDataChangeUpdateTime(now);
      mapper.insert(toEntity(dao));
    }
    return true;
  }

  @Override
  public SceneInfo save(SceneInfo sceneInfo) {
    long now = System.currentTimeMillis();
    SceneInfoEntity existing = mapper.selectByPlanItemCategory(sceneInfo.getPlanId(),
        sceneInfo.getPlanItemId(), sceneInfo.getCategoryKey());
    SceneInfoCollection stored;
    if (existing == null) {
      // upsert-insert branch: mirror the mongo setOnInsert fields
      stored = new SceneInfoCollection();
      stored.setId(MysqlJsonSupport.newId());
      stored.setPlanId(sceneInfo.getPlanId());
      stored.setPlanItemId(sceneInfo.getPlanItemId());
      stored.setCategoryKey(sceneInfo.getCategoryKey());
      stored.setCode(sceneInfo.getCode());
      stored.setCount(0);
      stored.setDataCreateTime(new Date());
      stored.setDataChangeCreateTime(now);
      stored.setSubSceneInfoMap(new HashMap<>());
    } else {
      stored = MysqlJsonSupport.readJson(existing.getDoc(), SceneInfoCollection.class);
    }
    // update.inc(count)
    stored.setCount(stored.getCount() + 1);

    Map<String, SubSceneInfo> subSceneInfoMap = sceneInfo.getSubSceneInfoMap();
    if (MapUtils.isNotEmpty(subSceneInfoMap)) {
      String groupKey = subSceneInfoMap.keySet().iterator().next();
      SubSceneInfo subSceneInfo = subSceneInfoMap.get(groupKey);
      if (stored.getSubSceneInfoMap() == null) {
        stored.setSubSceneInfoMap(new HashMap<>());
      }
      SubSceneInfoDao storedSub = stored.getSubSceneInfoMap().get(groupKey);
      if (storedSub == null) {
        storedSub = new SubSceneInfoDao();
        storedSub.setCount(0);
        stored.getSubSceneInfoMap().put(groupKey, storedSub);
      }
      // update.inc(subSceneInfoMap.<groupKey>.count) + set code / recordId / replayId
      storedSub.setCount(storedSub.getCount() + 1);
      storedSub.setCode(subSceneInfo.getCode());
      storedSub.setRecordId(subSceneInfo.getRecordId());
      storedSub.setReplayId(subSceneInfo.getReplayId());
    }
    stored.setDataChangeUpdateTime(now);

    SceneInfoEntity entity = toEntity(stored);
    if (existing == null) {
      mapper.insert(entity);
    } else {
      entity.setId(existing.getId());
      mapper.updateById(entity);
    }
    return CONVERTER.dtoFromDao(stored);
  }

  @Override
  public List<SceneInfo> querySceneInfo(String planId, String planItemId) {
    return mapper.selectByPlanIdPlanItemId(planId, planItemId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), SceneInfoCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public boolean removeByPlanItemId(Set<String> planItemIds) {
    if (CollectionUtils.isEmpty(planItemIds)) {
      return false;
    }
    return mapper.deleteByPlanItemIds(planItemIds) > 0;
  }

  @Override
  public boolean removeById(Set<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return false;
    }
    return mapper.deleteByIds(ids) > 0;
  }

  @Override
  public boolean update(SceneInfo sceneInfo) {
    long now = System.currentTimeMillis();
    sceneInfo.setDataChangeCreateTime(null);
    sceneInfo.setDataChangeUpdateTime(now);
    SceneInfoCollection incoming = CONVERTER.daoFromDto(sceneInfo);
    SceneInfoEntity existing = StringUtils.isEmpty(sceneInfo.getId()) ? null
        : mapper.selectById(sceneInfo.getId());
    if (existing != null) {
      // appendFullProperties: merge the non-null incoming fields onto the stored doc
      String merged = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), incoming);
      SceneInfoCollection stored = MysqlJsonSupport.readJson(merged, SceneInfoCollection.class);
      stored.setId(existing.getId());
      stored.setDataChangeCreateTime(existing.getDataChangeCreateTime());
      stored.setDataChangeUpdateTime(now);
      mapper.updateById(toEntity(stored));
    } else {
      if (StringUtils.isEmpty(incoming.getId())) {
        incoming.setId(MysqlJsonSupport.newId());
      }
      incoming.setDataChangeUpdateTime(now);
      mapper.insert(toEntity(incoming));
    }
    return true;
  }

  private SceneInfoEntity toEntity(SceneInfoCollection collection) {
    SceneInfoEntity entity = new SceneInfoEntity();
    entity.setId(collection.getId());
    entity.setPlanId(collection.getPlanId());
    entity.setPlanItemId(collection.getPlanItemId());
    entity.setCategoryKey(collection.getCategoryKey());
    entity.setCode(collection.getCode());
    entity.setReCalculated(collection.isReCalculated());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
