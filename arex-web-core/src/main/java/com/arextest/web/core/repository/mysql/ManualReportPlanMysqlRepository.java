package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.ManualReportPlanRepository;
import com.arextest.web.model.dao.mongodb.ManualReportPlanCollection;
import com.arextest.web.model.dto.manualreport.ManualReportPlanDto;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ManualReportPlanRepositoryImpl}, active when
 * arex.api.repository.type=mysql (the default). The plan is stored as a whole
 * document; the mapstruct converter shares the simple name
 * {@code ManualReportPlanMapper} with the MyBatis mapper, so it is referenced by
 * its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ManualReportPlanMysqlRepository implements ManualReportPlanRepository {

  private static final com.arextest.web.model.mapper.ManualReportPlanMapper CONVERTER =
      com.arextest.web.model.mapper.ManualReportPlanMapper.INSTANCE;

  private final ManualReportPlanMapper mapper;

  @Override
  public ManualReportPlanDto initManualReportPlan(ManualReportPlanDto dto) {
    ManualReportPlanCollection dao = CONVERTER.daoFromDto(dto);
    long now = System.currentTimeMillis();
    // mongo relied on the auto-generated _id plus initInsertObject timestamps
    dao.setId(MysqlJsonSupport.newId());
    dao.setDataChangeCreateTime(now);
    dao.setDataChangeUpdateTime(now);
    mapper.insert(toEntity(dao));
    return CONVERTER.dtoFromDao(dao);
  }

  private ManualReportPlanEntity toEntity(ManualReportPlanCollection collection) {
    ManualReportPlanEntity entity = new ManualReportPlanEntity();
    entity.setId(collection.getId());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
