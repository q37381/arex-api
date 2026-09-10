package com.arextest.web.core.repository.mysql;

import com.arextest.web.common.LogUtils;
import com.arextest.web.core.repository.LabelRepository;
import com.arextest.web.model.dao.mongodb.LabelCollection;
import com.arextest.web.model.dto.LabelDto;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code LabelRepositoryImpl}. The mapstruct converter shares
 * the simple name {@code LabelMapper} with the MyBatis mapper, so it is
 * referenced by its fully-qualified name.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class LabelMysqlRepository implements LabelRepository {

  private static final com.arextest.web.model.mapper.LabelMapper CONVERTER =
      com.arextest.web.model.mapper.LabelMapper.INSTANCE;

  private final LabelMapper mapper;

  @Override
  public boolean saveLabel(LabelDto dto) {
    try {
      LabelCollection dao = CONVERTER.daoFromDto(dto);
      long now = System.currentTimeMillis();
      if (StringUtils.isEmpty(dao.getId())) {
        dao.setId(MysqlJsonSupport.newId());
        dao.setDataChangeCreateTime(now);
      }
      dao.setDataChangeUpdateTime(now);
      mapper.upsertById(dao);
      return true;
    } catch (Exception e) {
      LogUtils.error(LOGGER, "Failed to save label.", e);
      return false;
    }
  }

  @Override
  public boolean removeLabel(String labelId) {
    return mapper.deleteById(labelId) > 0;
  }

  @Override
  public List<LabelDto> queryLabelsByWorkspaceId(String workspaceId) {
    return mapper.selectByWorkspaceId(workspaceId).stream()
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }
}
