package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.PreprocessConfigRepository;
import com.arextest.web.model.dao.mongodb.PreprocessConfigCollection;
import com.arextest.web.model.dto.PreprocessConfigDto;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code PreprocessConfigRepositoryImpl}: upsert the index by
 * name (unique key), returning the post-upsert row like mongo's returnNew.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class PreprocessConfigMysqlRepository implements PreprocessConfigRepository {

  private static final com.arextest.web.model.mapper.PreprocessConfigMapper CONVERTER =
      com.arextest.web.model.mapper.PreprocessConfigMapper.INSTANCE;

  private final PreprocessConfigMapper mapper;

  @Override
  public PreprocessConfigDto updateIndex(String name, String index) {
    if (StringUtils.isEmpty(name) || StringUtils.isEmpty(index)) {
      return null;
    }
    long now = System.currentTimeMillis();
    PreprocessConfigCollection collection = new PreprocessConfigCollection();
    collection.setId(MysqlJsonSupport.newId());
    collection.setName(name);
    collection.setIndex(index);
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    mapper.upsertByName(collection);
    return CONVERTER.dtoFromDao(mapper.selectByName(name));
  }

  @Override
  public PreprocessConfigDto queryConfig(String name) {
    if (StringUtils.isEmpty(name)) {
      return null;
    }
    return CONVERTER.dtoFromDao(mapper.selectByName(name));
  }
}
