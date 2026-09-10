package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.ManualReportCaseRepository;
import com.arextest.web.model.dao.mongodb.ManualReportCaseCollection;
import com.arextest.web.model.dto.manualreport.ManualReportCaseDto;
import com.arextest.web.model.dto.manualreport.SaveManualReportCaseDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code ManualReportCaseRepositoryImpl}, active when
 * arex.api.repository.type=mysql (the default). The case document nests body /
 * auth / script / key-value structures, so it is stored whole as JSON in
 * {@code doc} with planItemId and diffResultCode promoted to columns.
 *
 * <p>{@code saveManualReportCaseResult} mirrors mongo's
 * {@code findAndModify(appendFullProperties)}: only the non-null incoming fields
 * (baseMsg / testMsg / logs / diffResultCode) are merged onto the stored
 * document. The mapstruct converter shares the simple name
 * {@code ManualReportCaseMapper} with the MyBatis mapper, so it is referenced by
 * its fully-qualified name.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class ManualReportCaseMysqlRepository implements ManualReportCaseRepository {

  private static final com.arextest.web.model.mapper.ManualReportCaseMapper CONVERTER =
      com.arextest.web.model.mapper.ManualReportCaseMapper.INSTANCE;

  private final ManualReportCaseMapper mapper;

  @Override
  public List<ManualReportCaseDto> initManualReportCases(List<ManualReportCaseDto> caseDtos) {
    if (CollectionUtils.isEmpty(caseDtos)) {
      return Collections.emptyList();
    }
    long now = System.currentTimeMillis();
    List<ManualReportCaseCollection> daos = CONVERTER.daoFromDtoList(caseDtos);
    List<ManualReportCaseEntity> entities = new ArrayList<>(daos.size());
    for (ManualReportCaseCollection dao : daos) {
      // mongo insertAll generated each _id; assign one and keep it on the dao so
      // the returned dto carries the same id
      dao.setId(MysqlJsonSupport.newId());
      dao.setDataChangeCreateTime(now);
      dao.setDataChangeUpdateTime(now);
      entities.add(toEntity(dao));
    }
    mapper.insertBatch(entities);
    return daos.stream().map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<ManualReportCaseDto> queryManualReportCases(List<String> ids) {
    if (CollectionUtils.isEmpty(ids)) {
      return Collections.emptyList();
    }
    return mapper.selectByIds(ids).stream()
        .map(e -> MysqlJsonSupport.readJson(e.getDoc(), ManualReportCaseCollection.class))
        .filter(Objects::nonNull)
        .map(CONVERTER::dtoFromDao)
        .collect(Collectors.toList());
  }

  @Override
  public boolean saveManualReportCaseResult(SaveManualReportCaseDto caseDto) {
    try {
      ManualReportCaseEntity existing = mapper.selectById(caseDto.getId());
      if (existing == null) {
        // mongo findAndModify without upsert is a no-op success when unmatched
        return true;
      }
      long now = System.currentTimeMillis();
      ManualReportCaseCollection incoming = CONVERTER.daoFromDto(caseDto);
      String merged = MysqlJsonSupport.mergeNonNullDoc(existing.getDoc(), incoming);
      ManualReportCaseCollection stored =
          MysqlJsonSupport.readJson(merged, ManualReportCaseCollection.class);
      if (stored == null) {
        return false;
      }
      stored.setId(existing.getId());
      stored.setDataChangeCreateTime(existing.getDataChangeCreateTime());
      stored.setDataChangeUpdateTime(now);
      mapper.updateById(toEntity(stored));
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  private ManualReportCaseEntity toEntity(ManualReportCaseCollection collection) {
    ManualReportCaseEntity entity = new ManualReportCaseEntity();
    entity.setId(collection.getId());
    entity.setPlanItemId(collection.getPlanItemId());
    entity.setDiffResultCode(collection.getDiffResultCode());
    entity.setDoc(MysqlJsonSupport.writeJson(collection));
    entity.setDataChangeCreateTime(collection.getDataChangeCreateTime());
    entity.setDataChangeUpdateTime(collection.getDataChangeUpdateTime());
    return entity;
  }
}
