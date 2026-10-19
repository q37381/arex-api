package com.arextest.web.core.business;

import com.arextest.common.jwt.JWTService;
import com.arextest.config.repository.SystemConfigurationRepository;
import com.arextest.config.system.SystemConfigKeys;
import jakarta.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Allow-list guarding the writes of globally effective configuration (global defaults and the
 * system config keys). Any authenticated account could previously change values that take effect
 * for every application of the platform, which does not belong to a per-user setting.
 *
 * <p>The list is itself global: the {@code admin_users} document of {@code config_system} wins, the
 * {@code arex.admin.users} deployment property is the bootstrap default. When neither holds an
 * entry the guard stays open and warns once, so an installation is never locked out by a missing
 * allow-list.
 */
@Slf4j
@Component
public class SystemAdminPermission {

  private static final String SEPARATOR = ",";

  @Resource
  private SystemConfigurationRepository systemConfigurationRepository;

  @Resource
  private JWTService jwtService;

  /**
   * Comma separated accounts, used until an administrator maintains the list in the database.
   */
  @Value("${arex.admin.users:}")
  private String yamlAdminUsers;

  private volatile boolean openWarningLogged;

  public boolean isAdministratorByToken(String token) {
    return isAdministrator(resolveUserName(token));
  }

  public boolean isAdministrator(String userName) {
    Set<String> administrators = administratorNames();
    if (administrators.isEmpty()) {
      warnOpenOnce();
      return true;
    }
    return StringUtils.isNotEmpty(userName) && administrators.contains(userName);
  }

  private Set<String> administratorNames() {
    Set<String> stored = loadStoredAdministrators();
    if (CollectionUtils.isNotEmpty(stored)) {
      return stored;
    }
    return parseNames(yamlAdminUsers);
  }

  private Set<String> loadStoredAdministrators() {
    try {
      return systemConfigurationRepository.getGlobalConfig(SystemConfigKeys.ADMIN_USERS);
    } catch (RuntimeException e) {
      LOGGER.error("load {} failed", SystemConfigKeys.ADMIN_USERS.key(), e);
      return Collections.emptySet();
    }
  }

  private Set<String> parseNames(String value) {
    if (StringUtils.isBlank(value)) {
      return Collections.emptySet();
    }
    Set<String> names = new LinkedHashSet<>();
    Arrays.stream(value.split(SEPARATOR))
        .map(String::trim)
        .filter(StringUtils::isNotEmpty)
        .forEach(names::add);
    return names;
  }

  private String resolveUserName(String token) {
    if (StringUtils.isEmpty(token)) {
      return null;
    }
    try {
      return jwtService.getUserName(token);
    } catch (RuntimeException e) {
      LOGGER.warn("resolve user name from the access token failed", e);
      return null;
    }
  }

  private void warnOpenOnce() {
    if (openWarningLogged) {
      return;
    }
    openWarningLogged = true;
    LOGGER.warn("no administrator configured in neither {} nor arex.admin.users, "
        + "the global configuration is writable by every account", SystemConfigKeys.ADMIN_USERS.key());
  }
}
