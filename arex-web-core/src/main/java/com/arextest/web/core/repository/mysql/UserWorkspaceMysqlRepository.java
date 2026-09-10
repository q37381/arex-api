package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.UserWorkspaceRepository;
import com.arextest.web.model.dto.filesystem.UserWorkspaceDto;
import com.arextest.web.model.enums.InvitationType;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link UserWorkspaceRepository}, active when
 * arex.api.repository.type=mysql (the default). Mirrors the mongo edition:
 * upsert-by-(userName, workspaceId), a 7-day token verification window, and the
 * same field projections (token/status/userName omitted where the mongo query
 * excluded them).
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class UserWorkspaceMysqlRepository implements UserWorkspaceRepository {

  private static final long VERIFY_WINDOW_MS = 7L * 24 * 60 * 60 * 1000;

  private final UserWorkspaceMapper userWorkspaceMapper;

  @Override
  public UserWorkspaceDto queryUserWorkspace(String userName, String workspaceId) {
    UserWorkspaceEntity entity = userWorkspaceMapper.selectByUserAndWorkspace(userName,
        workspaceId);
    if (entity == null) {
      return null;
    }
    UserWorkspaceDto dto = toDto(entity);
    dto.setToken(null);
    return dto;
  }

  @Override
  public UserWorkspaceDto update(UserWorkspaceDto dto) {
    UserWorkspaceEntity existing = userWorkspaceMapper.selectByUserAndWorkspace(dto.getUserName(),
        dto.getWorkspaceId());
    UserWorkspaceEntity entity = toEntity(dto);
    long now = System.currentTimeMillis();
    if (existing != null) {
      entity.setId(existing.getId());
      entity.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    } else {
      entity.setId(MysqlJsonSupport.newId());
      entity.setDataChangeCreateTime(now);
    }
    entity.setDataChangeUpdateTime(now);
    userWorkspaceMapper.upsert(entity);
    return toDto(entity);
  }

  @Override
  public Boolean verify(UserWorkspaceDto dto) {
    return userWorkspaceMapper.countVerify(dto.getUserName(), dto.getWorkspaceId(), dto.getToken(),
        System.currentTimeMillis() - VERIFY_WINDOW_MS) > 0;
  }

  @Override
  public List<UserWorkspaceDto> queryWorkspacesByUser(String userName) {
    return userWorkspaceMapper.selectByUserAndStatus(userName, InvitationType.INVITED).stream()
        .map(entity -> {
          UserWorkspaceDto dto = toDto(entity);
          dto.setToken(null);
          dto.setStatus(null);
          dto.setUserName(null);
          return dto;
        }).collect(Collectors.toList());
  }

  @Override
  public List<UserWorkspaceDto> queryUsersByWorkspace(String workspaceId) {
    return userWorkspaceMapper.selectByWorkspaceId(workspaceId).stream().map(entity -> {
      UserWorkspaceDto dto = toDto(entity);
      dto.setToken(null);
      return dto;
    }).collect(Collectors.toList());
  }

  @Override
  public Boolean remove(String userName, String workspaceId) {
    return userWorkspaceMapper.deleteByUserAndWorkspace(userName, workspaceId) > 0;
  }

  @Override
  public Boolean removeByWorkspaceId(String workspaceId) {
    return userWorkspaceMapper.deleteByWorkspaceId(workspaceId) > 0;
  }

  private static UserWorkspaceEntity toEntity(UserWorkspaceDto dto) {
    UserWorkspaceEntity entity = new UserWorkspaceEntity();
    entity.setUserName(dto.getUserName());
    entity.setWorkspaceId(dto.getWorkspaceId());
    entity.setRole(dto.getRole());
    entity.setStatus(dto.getStatus());
    entity.setToken(dto.getToken());
    return entity;
  }

  private static UserWorkspaceDto toDto(UserWorkspaceEntity entity) {
    UserWorkspaceDto dto = new UserWorkspaceDto();
    dto.setUserName(entity.getUserName());
    dto.setWorkspaceId(entity.getWorkspaceId());
    dto.setRole(entity.getRole());
    dto.setStatus(entity.getStatus());
    dto.setToken(entity.getToken());
    return dto;
  }
}
