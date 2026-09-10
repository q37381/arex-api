package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.LogsRepository;
import com.arextest.web.model.dao.mongodb.LogsCollection;
import com.arextest.web.model.dto.LogsDto;
import com.arextest.web.model.params.QueryLogsParam;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code LogsRepositoryImpl} (read-only). Each row's whole
 * document is deserialized back to {@code LogsCollection} before mapping. The
 * mapstruct converter shares the simple name {@code LogsMapper} with the MyBatis
 * mapper, so it is referenced by its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class LogsMysqlRepository implements LogsRepository {

  private static final com.arextest.web.model.mapper.LogsMapper CONVERTER =
      com.arextest.web.model.mapper.LogsMapper.INSTANCE;

  private final LogsMapper mapper;

  @Override
  public List<LogsDto> queryLogs(QueryLogsParam param) {
    return mapper.queryLogs(param).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), LogsCollection.class))
        .filter(java.util.Objects::nonNull)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }
}
