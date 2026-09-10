package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.MessagePreprocessRepository;
import com.arextest.web.model.dao.mongodb.MessagePreprocessCollection;
import com.arextest.web.model.dto.MessagePreprocessDto;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code MessagePreprocessRepositoryImpl}: upsert by
 * {@code (key, path)} setting publishDate only on insert, returning the
 * post-upsert row like mongo's returnNew.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class MessagePreprocessMysqlRepository implements MessagePreprocessRepository {

  private static final com.arextest.web.model.mapper.MessagePreprocessMapper CONVERTER =
      com.arextest.web.model.mapper.MessagePreprocessMapper.INSTANCE;

  private final MessagePreprocessMapper mapper;

  @Override
  public MessagePreprocessDto update(MessagePreprocessDto dto) {
    if (dto == null) {
      return null;
    }
    long now = System.currentTimeMillis();
    MessagePreprocessCollection collection = new MessagePreprocessCollection();
    collection.setId(MysqlJsonSupport.newId());
    collection.setKey(dto.getKey());
    collection.setPath(dto.getPath());
    collection.setPublishDate(now);
    collection.setDataChangeCreateTime(now);
    collection.setDataChangeUpdateTime(now);
    mapper.upsertByKeyPath(collection);
    return CONVERTER.dtoFromDao(mapper.selectByKeyPath(dto.getKey(), dto.getPath()));
  }

  @Override
  public List<MessagePreprocessDto> queryMessagesByKey(String key) {
    return mapper.selectByKey(key).stream().map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }
}
