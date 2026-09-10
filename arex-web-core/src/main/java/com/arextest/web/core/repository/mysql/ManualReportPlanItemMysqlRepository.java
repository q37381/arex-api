package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.ManualReportPlanItemRepository;
import com.arextest.web.model.dao.mongodb.ManualReportPlanItemCollection;
import com.arextest.web.model.dto.manualreport.ManualReportPlanItemDto;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ManualReportPlanItemRepositoryImpl}, active when
 * arex.api.repository.type=mysql (the default). The plan item (with its nested
 * testAddress) is stored as a whole document and planId is promoted as the
 * logical FK. The mapstruct converter shares the simple name
 * {@code ManualReportPlanItemMapper} with the MyBatis mapper, so it is
 * referenced by its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ManualReportPlanItemMysqlRepository implements ManualReportPlanItemRepository {

  private static final com.arextest.web.model.mapper.ManualReportPlanItemMapper CONVERTER =
      com.arextest.web.model.mapper.ManualReportPlanItemMapper.INSTANCE;

  private final ManualReportPlanItemMapper mapper;

  @Override
  public ManualReportPlanItemDto initManualReportPlanItems(ManualReportPlanItemDto planItemDto) {
    ManualReportPlanItemCollection dao = CONVERTER.daoFromDto(planItemDto);
    long now = System.currentTimeMillis();
    dao.setId(MysqlJsonSupport.newId());
    dao.setDataChangeCreateTime(now);
    dao.setDataChangeUpdateTime(now);
    mapper.insert(toEntity(dao));
    return CONVERTER.dtoFromDao(dao);
  }

  private ManualReportPlanItemEntity toEntity(ManualReportPlanItemCollection collection) {
    ManualReportPlanItemEntity entity = new ManualReportPlanItemEntity();
    entity.setId(collection.getId());
    entity.setPlanId(collection.getPlanId());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
