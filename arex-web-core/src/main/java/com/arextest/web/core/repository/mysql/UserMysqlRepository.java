package com.arextest.web.core.repository.mysql;

import com.arextest.web.core.repository.UserRepository;
import com.arextest.web.model.dto.UserDto;
import com.arextest.web.model.enums.UserStatusType;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Mysql implementation of {@link UserRepository}, active when
 * arex.api.repository.type=mysql (the default). Mirrors the mongo edition's
 * semantics: upsert-by-userName for save/update, addToSet/pull for favorite
 * apps, and the same 5-minute verification window.
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "arex.api.repository.type", havingValue = "mysql",
    matchIfMissing = true)
public class UserMysqlRepository implements UserRepository {

  private static final int DEFAULT_LIMIT = 5;
  private static final long VERIFY_WINDOW_MS = 5 * 60 * 1000L;

  private final UserMapper userMapper;

  @Override
  public Boolean saveUser(UserDto user) {
    upsert(user);
    return true;
  }

  @Override
  public Boolean verify(String userName, String verificationCode) {
    return userMapper.countVerify(userName, verificationCode,
        System.currentTimeMillis() - VERIFY_WINDOW_MS) > 0;
  }

  @Override
  public UserDto queryUserProfile(String userName) {
    UserEntity entity = userMapper.selectByUserName(userName);
    if (entity == null) {
      return null;
    }
    // Keep the stored verification_code so the temporary db-code login can compare
    // it; the profile REST contract does not expose this field, so it is not leaked.
    return toDto(entity);
  }

  @Override
  public Boolean updateUserProfile(UserDto user) {
    try {
      upsert(user);
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  @Override
  public Boolean existUserName(String userName) {
    return userMapper.selectByUserName(userName) != null;
  }

  @Override
  public Boolean insertUserFavoriteApp(String userName, String favoriteApp) {
    UserEntity entity = userMapper.selectByUserName(userName);
    long now = System.currentTimeMillis();
    Set<String> apps = entity == null ? new LinkedHashSet<>() : toAppSet(entity.getFavoriteApps());
    boolean changed = apps.add(favoriteApp);
    if (entity == null) {
      UserEntity created = new UserEntity();
      created.setId(MysqlJsonSupport.newId());
      created.setUserName(userName);
      created.setFavoriteApps(MysqlJsonSupport.writeJson(new ArrayList<>(apps)));
      created.setDataChangeCreateTime(now);
      created.setDataChangeUpdateTime(now);
      return userMapper.upsert(created) > 0;
    }
    if (!changed) {
      return false;
    }
    return userMapper.updateFavoriteApps(userName,
        MysqlJsonSupport.writeJson(new ArrayList<>(apps)), now) > 0;
  }

  @Override
  public Boolean removeUserFavoriteApp(String userName, String favoriteApp) {
    UserEntity entity = userMapper.selectByUserName(userName);
    if (entity == null) {
      return false;
    }
    Set<String> apps = toAppSet(entity.getFavoriteApps());
    if (!apps.remove(favoriteApp)) {
      return false;
    }
    return userMapper.updateFavoriteApps(userName,
        MysqlJsonSupport.writeJson(new ArrayList<>(apps)), System.currentTimeMillis()) > 0;
  }

  @Override
  public List<UserDto> queryVerifiedUseWithKeyword(String keyword) {
    return userMapper.queryVerifiedWithKeyword(UserStatusType.GUEST, keyword, DEFAULT_LIMIT)
        .stream().map(UserMysqlRepository::toDto).collect(Collectors.toList());
  }

  private int upsert(UserDto user) {
    UserEntity existing = userMapper.selectByUserName(user.getUserName());
    UserEntity entity = toEntity(user);
    long now = System.currentTimeMillis();
    if (existing != null) {
      entity.setId(existing.getId());
      entity.setDataChangeCreateTime(existing.getDataChangeCreateTime());
    } else if (StringUtils.isBlank(entity.getId())) {
      entity.setId(MysqlJsonSupport.newId());
      entity.setDataChangeCreateTime(now);
    }
    entity.setDataChangeUpdateTime(now);
    return userMapper.upsert(entity);
  }

  private static UserEntity toEntity(UserDto dto) {
    UserEntity entity = new UserEntity();
    entity.setId(dto.getId());
    entity.setUserName(dto.getUserName());
    entity.setVerificationCode(dto.getVerificationCode());
    entity.setVerificationTime(dto.getVerificationTime());
    entity.setProfile(dto.getProfile());
    entity.setFavoriteApps(MysqlJsonSupport.writeJson(dto.getFavoriteApps()));
    entity.setStatus(dto.getStatus());
    return entity;
  }

  private static UserDto toDto(UserEntity entity) {
    UserDto dto = new UserDto();
    dto.setId(entity.getId());
    dto.setUserName(entity.getUserName());
    dto.setVerificationCode(entity.getVerificationCode());
    dto.setVerificationTime(entity.getVerificationTime());
    dto.setProfile(entity.getProfile());
    dto.setFavoriteApps(
        MysqlJsonSupport.readJson(entity.getFavoriteApps(), new TypeReference<List<String>>() {
        }));
    dto.setStatus(entity.getStatus());
    return dto;
  }

  private static Set<String> toAppSet(String json) {
    List<String> list = MysqlJsonSupport.readJson(json, new TypeReference<List<String>>() {
    });
    return list == null ? new LinkedHashSet<>() : new LinkedHashSet<>(list);
  }
}
