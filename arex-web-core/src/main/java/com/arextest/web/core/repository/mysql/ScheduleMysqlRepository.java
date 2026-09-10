package com.arextest.web.core.repository.mysql;

import com.arextest.config.repository.ConfigRepositoryProvider;
import com.arextest.web.model.contract.contracts.config.replay.ScheduleConfiguration;
import com.arextest.web.model.dao.mongodb.ReplayScheduleConfigCollection;
import com.arextest.web.model.mapper.ReplayScheduleConfigMapper;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ScheduleConfigurationRepositoryImpl}. Only the six
 * methods the mongo bean overrides are implemented here; the remaining
 * {@code ConfigRepositoryProvider} methods keep their interface defaults exactly
 * as the mongo bean does. {@code update} mirrors mongo's
 * {@code appendSpecifiedProperties} (only targetEnv / sendMaxQps / offsetDays /
 * mockHandlerJarUrl, plus excludeOperationMap when present) by merging those
 * fields onto the stored whole document.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ScheduleMysqlRepository implements ConfigRepositoryProvider<ScheduleConfiguration> {

  private static final ReplayScheduleConfigMapper CONVERTER =
      ReplayScheduleConfigMapper.INSTANCE;

  private final ScheduleMapper mapper;

  @Override
  public List<ScheduleConfiguration> list() {
    return mapper.selectAll().stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReplayScheduleConfigCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<ScheduleConfiguration> listBy(String appId) {
    return mapper.selectByAppId(appId).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ReplayScheduleConfigCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public boolean update(ScheduleConfiguration configuration) {
    List<ScheduleEntity> existing = mapper.selectByAppId(configuration.getAppId());
    if (existing.isEmpty()) {
      return false;
    }
    ScheduleEntity entity = existing.get(0);
    ReplayScheduleConfigCollection stored =
        MysqlJsonSupport.readJson(entity.getDoc(), ReplayScheduleConfigCollection.class);
    if (configuration.getTargetEnv() != null) {
      stored.setTargetEnv(configuration.getTargetEnv());
    }
    if (configuration.getSendMaxQps() != null) {
      stored.setSendMaxQps(configuration.getSendMaxQps());
    }
    if (configuration.getOffsetDays() != null) {
      stored.setOffsetDays(configuration.getOffsetDays());
    }
    if (configuration.getMockHandlerJarUrl() != null) {
      stored.setMockHandlerJarUrl(configuration.getMockHandlerJarUrl());
    }
    if (configuration.getExcludeOperationMap() != null) {
      stored.setExcludeOperationMap(
          MysqlJsonSupport.writeJson(configuration.getExcludeOperationMap()));
    }
    long now = System.currentTimeMillis();
    stored.setDataChangeUpdateTime(now);
    entity.setDoc(MysqlJsonSupport.writeJson(stored));
    entity.setDataChangeUpdateTime(now);
    return mapper.updateById(entity) > 0;
  }

  @Override
  public boolean remove(ScheduleConfiguration configuration) {
    return mapper.deleteByAppId(configuration.getAppId()) > 0;
  }

  @Override
  public boolean insert(ScheduleConfiguration configuration) {
    ReplayScheduleConfigCollection dao = CONVERTER.daoFromDto(configuration);
    dao.setId(MysqlJsonSupport.newId());
    mapper.insert(toEntity(dao));
    return dao.getId() != null;
  }

  @Override
  public boolean removeByAppId(String appId) {
    return mapper.deleteByAppId(appId) > 0;
  }

  private ScheduleEntity toEntity(ReplayScheduleConfigCollection collection) {
    ScheduleEntity entity = new ScheduleEntity();
    entity.setId(collection.getId());
    entity.setAppId(collection.getAppId());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
