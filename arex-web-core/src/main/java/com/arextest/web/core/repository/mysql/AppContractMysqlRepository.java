package com.arextest.web.core.repository.mysql;

import com.arextest.web.common.LogUtils;
import com.arextest.web.core.repository.AppContractRepository;
import com.arextest.web.model.dao.mongodb.AppContractCollection;
import com.arextest.web.model.dto.AppContractDto;
import com.arextest.web.model.enums.ContractTypeEnum;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql edition of {@code AppContractRepositoryImpl}. The collection is flat, so
 * the row is the collection itself. mongo's {@code findAndModify(upsert,
 * returnNew)} with {@code appendFullProperties} is reproduced by a locate-then-
 * update-or-insert sequence whose update only sets non-null columns. The
 * mapstruct converter shares the simple name {@code AppContractMapper} with the
 * MyBatis mapper, so it is referenced by its fully-qualified name.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class AppContractMysqlRepository implements AppContractRepository {

  private static final com.arextest.web.model.mapper.AppContractMapper CONVERTER =
      com.arextest.web.model.mapper.AppContractMapper.INSTANCE;

  private final AppContractMapper mapper;

  @Override
  public boolean update(List<AppContractDto> appContractDtos) {
    try {
      long now = System.currentTimeMillis();
      for (AppContractDto dto : appContractDtos) {
        AppContractCollection existing = locateForUpdate(dto);
        if (existing == null) {
          continue;
        }
        AppContractCollection incoming = CONVERTER.daoFromDto(dto);
        incoming.setId(existing.getId());
        incoming.setDataChangeUpdateTime(now);
        mapper.updateById(incoming);
      }
    } catch (Exception e) {
      LogUtils.error(LOGGER, "updateById failed! list:{}", appContractDtos, e);
      return false;
    }
    return true;
  }

  @Override
  public boolean upsert(AppContractDto appContractDto) {
    return saveOrInsert(appContractDto, locateForUpdate(appContractDto)) != null;
  }

  @Override
  public List<AppContractDto> insert(List<AppContractDto> appContractDtos) {
    List<AppContractDto> result = new ArrayList<>();
    long now = System.currentTimeMillis();
    for (AppContractDto dto : appContractDtos) {
      AppContractCollection dao = CONVERTER.daoFromDto(dto);
      dao.setId(MysqlJsonSupport.newId());
      dao.setDataChangeCreateTime(now);
      dao.setDataChangeUpdateTime(now);
      mapper.insert(dao);
      result.add(CONVERTER.dtoFromDao(dao));
    }
    return result;
  }

  @Override
  public List<AppContractDto> queryAppContractListByOpIds(List<String> operationList,
      List<String> filterFields) {
    // filterFields is a mongo projection optimization (excluded columns); the
    // mysql edition returns full rows, a functional superset of the projection.
    return mapper.selectByOperationIds(operationList).stream()
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public AppContractDto queryAppContractByType(String id, Integer contractType) {
    AppContractCollection dao;
    switch (ContractTypeEnum.from(contractType)) {
      case GLOBAL:
        dao = mapper.selectByAppIdAndType(id, contractType);
        break;
      case ENTRY:
        dao = mapper.selectByOperationIdAndType(id, contractType);
        break;
      case DEPENDENCY:
        dao = mapper.selectByIdAndType(id, contractType);
        break;
      default:
        return null;
    }
    return CONVERTER.dtoFromDao(dao);
  }

  @Override
  public AppContractDto queryById(String id) {
    return CONVERTER.dtoFromDao(mapper.selectById(id));
  }

  @Override
  public AppContractDto findAndModifyAppContract(AppContractDto appContractDto) {
    if (!isKnownType(appContractDto.getContractType())) {
      return null;
    }
    return CONVERTER.dtoFromDao(
        saveOrInsert(appContractDto, locateForFindAndModify(appContractDto)));
  }

  @Override
  public AppContractDto queryDependency(String operationId, String operationType,
      String operationName) {
    return CONVERTER.dtoFromDao(
        mapper.selectByDependency(operationId, operationType, operationName));
  }

  @Override
  public List<AppContractDto> queryAppContracts(String appId, String operationId) {
    return mapper.selectByAppIdOperationId(appId, operationId).stream()
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<AppContractDto> queryAppContracts(String appId) {
    return mapper.selectByAppId(appId).stream()
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  @Override
  public List<AppContractDto> queryDependencyWithAppId(String appId, String operationName,
      String operationType) {
    return mapper.selectDependencyWithAppId(appId, operationName, operationType).stream()
        .map(CONVERTER::dtoFromDao).collect(Collectors.toList());
  }

  /** mongo update/upsert locator: {@code (id | operationId | appId)} + contractType. */
  private AppContractCollection locateForUpdate(AppContractDto dto) {
    if (dto.getId() != null) {
      return mapper.selectByIdAndType(dto.getId(), dto.getContractType());
    } else if (dto.getOperationId() != null) {
      return mapper.selectByOperationIdAndType(dto.getOperationId(), dto.getContractType());
    } else if (dto.getAppId() != null) {
      return mapper.selectByAppIdAndType(dto.getAppId(), dto.getContractType());
    }
    return null;
  }

  /** mongo findAndModify locator: switch on contractType, then + contractType. */
  private AppContractCollection locateForFindAndModify(AppContractDto dto) {
    Integer type = dto.getContractType();
    if (Objects.equals(type, ContractTypeEnum.GLOBAL.getCode())) {
      return mapper.selectByAppIdAndType(dto.getAppId(), type);
    } else if (Objects.equals(type, ContractTypeEnum.ENTRY.getCode())) {
      return mapper.selectByOperationIdAndType(dto.getOperationId(), type);
    } else if (Objects.equals(type, ContractTypeEnum.DEPENDENCY.getCode())) {
      return mapper.selectByDependencyAndType(dto.getOperationId(), dto.getOperationType(),
          dto.getOperationName(), type);
    }
    return null;
  }

  private boolean isKnownType(Integer type) {
    return Objects.equals(type, ContractTypeEnum.GLOBAL.getCode())
        || Objects.equals(type, ContractTypeEnum.ENTRY.getCode())
        || Objects.equals(type, ContractTypeEnum.DEPENDENCY.getCode());
  }

  /**
   * Mirrors mongo's {@code findAndModify(upsert, returnNew)}: update the matched
   * row's non-null fields, or insert a new row when nothing matches. Returns the
   * post-write row.
   */
  private AppContractCollection saveOrInsert(AppContractDto dto, AppContractCollection existing) {
    AppContractCollection incoming = CONVERTER.daoFromDto(dto);
    long now = System.currentTimeMillis();
    if (existing != null) {
      incoming.setId(existing.getId());
      incoming.setDataChangeUpdateTime(now);
      mapper.updateById(incoming);
      return mapper.selectById(existing.getId());
    }
    incoming.setId(MysqlJsonSupport.newId());
    incoming.setDataChangeCreateTime(now);
    incoming.setDataChangeUpdateTime(now);
    mapper.insert(incoming);
    return incoming;
  }
}
