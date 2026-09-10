package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.ServletMockerRepository;
import com.arextest.web.model.dao.mongodb.ServletMockerCollection;
import com.arextest.web.model.dto.ServletMockerDto;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ServletMockerRepositoryImpl}. The mapstruct converter
 * shares the simple name {@code ServletMockerMapper} with the MyBatis mapper, so
 * it is referenced by its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ServletMockerMysqlRepository implements ServletMockerRepository {

  private static final com.arextest.web.model.mapper.ServletMockerMapper CONVERTER =
      com.arextest.web.model.mapper.ServletMockerMapper.INSTANCE;

  private final ServletMockerMapper mapper;

  @Override
  public List<ServletMockerDto> queryServletMockers(String index, Integer step) {
    List<ServletMockerCollection> result = StringUtils.isEmpty(index)
        ? mapper.selectRecent(step)
        : mapper.selectAfterIndex(index, step);
    return result.stream().map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }
}
