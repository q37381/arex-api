package com.arextest.web.core.business;

import com.arextest.common.model.classloader.RemoteJarClassLoader;
import com.arextest.common.utils.RemoteJarLoaderUtils;
import com.arextest.config.model.dao.config.SystemConfigurationCollection;
import com.arextest.config.model.dto.system.ComparePluginInfo;
import com.arextest.config.model.dto.system.RecordGlobalDefault;
import com.arextest.config.model.dto.system.SystemConfiguration;
import com.arextest.config.repository.SystemConfigurationRepository;
import com.arextest.config.system.SystemConfigKey;
import com.arextest.config.system.SystemConfigKeys;
import com.arextest.diff.service.DecompressService;
import com.arextest.web.core.business.config.record.RecordGlobalDefaultSeeder;
import com.arextest.web.model.contract.contracts.config.GlobalDefaultConfigType;
import com.arextest.web.model.contract.contracts.config.SystemConfigWithProperties;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * @author wildeslam.
 * @create 2024/2/23 15:21
 */
@Slf4j
@Service
public class SystemConfigurationService {

  @Resource
  private SystemConfigurationRepository systemConfigurationRepository;

  @Resource
  private ConfigLoadService configLoadService;

  @Resource
  private RecordGlobalDefaultSeeder recordGlobalDefaultSeeder;

  public boolean saveConfig(SystemConfiguration systemConfiguration) {
    List<SystemConfiguration> systemConfigurations = new ArrayList<>();
    List<String> removeKeys = new ArrayList<>();
    if (StringUtils.isNotBlank(systemConfiguration.getCallbackUrl())) {
      SystemConfiguration callbackUrl = new SystemConfiguration();
      callbackUrl.setCallbackUrl(systemConfiguration.getCallbackUrl());
      callbackUrl.setKey(SystemConfigurationCollection.KeySummary.CALLBACK_URL);
      systemConfigurations.add(callbackUrl);
    } else {
      removeKeys.add(SystemConfigurationCollection.KeySummary.CALLBACK_URL);
    }
    if (systemConfiguration.getDesensitizationJar() != null
        && StringUtils.isNotBlank(systemConfiguration.getDesensitizationJar().getJarUrl())) {
      SystemConfiguration desensitizationJar = new SystemConfiguration();
      desensitizationJar.setDesensitizationJar(systemConfiguration.getDesensitizationJar());
      desensitizationJar.setKey(SystemConfigurationCollection.KeySummary.DESERIALIZATION_JAR);
      systemConfigurations.add(desensitizationJar);
    } else {
      removeKeys.add(SystemConfigurationCollection.KeySummary.DESERIALIZATION_JAR);
    }
    if (systemConfiguration.getComparePluginInfo() != null
        && StringUtils.isNotBlank(systemConfiguration.getComparePluginInfo().getComparePluginUrl())) {
      SystemConfiguration comparePluginInfoConfig = new SystemConfiguration();
      ComparePluginInfo comparePluginInfo = systemConfiguration.getComparePluginInfo();
      comparePluginInfo.setTransMethodList(identifyTransformMethod(comparePluginInfo));
      comparePluginInfoConfig.setComparePluginInfo(comparePluginInfo);
      comparePluginInfoConfig.setKey(SystemConfigurationCollection.KeySummary.COMPARE_PLUGIN_INFO);
      systemConfigurations.add(comparePluginInfoConfig);
    } else {
      removeKeys.add(SystemConfigurationCollection.KeySummary.COMPARE_PLUGIN_INFO);
    }
    boolean flag = true;
    for (SystemConfiguration config : systemConfigurations) {
      try {
        systemConfigurationRepository.saveConfig(config);
      } catch (Exception e) {
        LOGGER.error("Failed to save system configuration: {}", config, e);
        flag = false;
      }
    }
    for (String key : removeKeys) {
      try {
        systemConfigurationRepository.deleteConfig(key);
      } catch (Exception e) {
        LOGGER.error("Failed to delete system configuration: {}", key, e);
        flag = false;
      }
    }
    return flag;
  }


  public SystemConfiguration getSystemConfigByKey(String key) {
    return systemConfigurationRepository.getSystemConfigByKey(key);
  }

  public SystemConfigWithProperties listSystemConfig() {
    List<SystemConfiguration> systemConfigurations = systemConfigurationRepository.getAllSystemConfigList();
    SystemConfiguration systemConfiguration = SystemConfiguration.mergeConfigs(
        systemConfigurations);
    return this.appendGlobalCompareConfig(
        configLoadService,
        systemConfiguration);
  }

  public boolean deleteSystemConfigByKey(String key) {
    return systemConfigurationRepository.deleteConfig(key);
  }

  /**
   * Persist the global configuration defaults. A {@code null} category (an empty collection
   * likewise) removes the stored key so resolvers fall back to the built-in YAML default. Adding a
   * new category needs only a new {@link SystemConfigKey} constant and the matching contract
   * field - no per-key switch.
   */
  public boolean saveGlobalDefaults(GlobalDefaultConfigType config) {
    if (config == null) {
      return false;
    }
    boolean recordSaved = upsertGlobal(SystemConfigKeys.RECORD_GLOBAL_DEFAULT,
        config.getRecordGlobalDefault());
    boolean flag = recordSaved;
    flag &= upsertGlobal(SystemConfigKeys.DYNAMIC_CLASS_GLOBAL_DEFAULT,
        config.getDynamicClassGlobalDefault());
    flag &= upsertGlobal(SystemConfigKeys.REPLAY_GLOBAL_DEFAULT, config.getReplayGlobalDefault());
    flag &= upsertGlobal(SystemConfigKeys.COMPARE_GLOBAL_DEFAULT, config.getCompareGlobalDefault());
    if (recordSaved) {
      // Seed once the global value is durable: applications still holding a blank recording field
      // start showing the same value the agent resolves at pull time. The seeding is best-effort,
      // a failure must not turn a successful global save into an error response.
      seedRecordGlobalDefault(config.getRecordGlobalDefault());
    }
    return flag;
  }

  private boolean upsertGlobal(SystemConfigKey<?> key, Object value) {
    try {
      boolean empty = value == null
          || (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty());
      if (empty) {
        // Deleting is idempotent here: the UI sends null for every category left blank, and a key
        // that was never stored removes 0 rows while already being in the wanted state.
        systemConfigurationRepository.deleteConfig(key.key());
        return true;
      }
      return systemConfigurationRepository.saveGlobalConfig(key, value);
    } catch (RuntimeException e) {
      LOGGER.error("save global default {} failed", key.key(), e);
      return false;
    }
  }

  private void seedRecordGlobalDefault(RecordGlobalDefault global) {
    try {
      recordGlobalDefaultSeeder.seed(global);
    } catch (RuntimeException e) {
      LOGGER.error("seed record global default failed", e);
    }
  }

  /**
   * Read back the global configuration defaults for the settings UI.
   */
  public GlobalDefaultConfigType getGlobalDefaults() {
    GlobalDefaultConfigType result = new GlobalDefaultConfigType();
    result.setRecordGlobalDefault(
        systemConfigurationRepository.getGlobalConfig(SystemConfigKeys.RECORD_GLOBAL_DEFAULT));
    result.setDynamicClassGlobalDefault(systemConfigurationRepository
        .getGlobalConfig(SystemConfigKeys.DYNAMIC_CLASS_GLOBAL_DEFAULT));
    result.setReplayGlobalDefault(
        systemConfigurationRepository.getGlobalConfig(SystemConfigKeys.REPLAY_GLOBAL_DEFAULT));
    result.setCompareGlobalDefault(
        systemConfigurationRepository.getGlobalConfig(SystemConfigKeys.COMPARE_GLOBAL_DEFAULT));
    return result;
  }

  private List<String> identifyTransformMethod(ComparePluginInfo comparePluginInfo) {
    String comparePluginUrl = comparePluginInfo.getComparePluginUrl();
    if (StringUtils.isEmpty(comparePluginUrl)) {
      return Collections.emptyList();
    }

    Set<String> result = new HashSet<>();
    try {
      RemoteJarClassLoader remoteJarClassLoader = RemoteJarLoaderUtils.loadJar(comparePluginUrl);
      List<DecompressService> decompressServices = RemoteJarLoaderUtils.loadService(
          DecompressService.class, remoteJarClassLoader);
      decompressServices.forEach(
          decompressService -> {
            if (decompressService.getAliasName() != null) {
              result.add(decompressService.getAliasName());
            }
          });
      remoteJarClassLoader.close();
    } catch (RuntimeException | IOException e) {
      LOGGER.error("identifyTransformMethod failed, url:{}, exception:{}", comparePluginUrl, e);
    }
    return new ArrayList<>(result);
  }

  private SystemConfigWithProperties appendGlobalCompareConfig(ConfigLoadService configLoadService,
      SystemConfiguration latestSystemConfig) {

    SystemConfigWithProperties systemConfigWithProperties = new SystemConfigWithProperties();
    BeanUtils.copyProperties(latestSystemConfig, systemConfigWithProperties);
    try {
      systemConfigWithProperties.setCompareNameToLower(
          Boolean.valueOf(configLoadService.getCompareNameToLower("true")));
      systemConfigWithProperties.setCompareNullEqualsEmpty(
          Boolean.valueOf(configLoadService.getCompareNullEqualsEmpty("true")));
      Long ignoredTimePrecisionMillis = Long.valueOf(
          configLoadService.getCompareIgnoredTimePrecisionMillis("2000"));
      systemConfigWithProperties.setCompareIgnoreTimePrecisionMillis(ignoredTimePrecisionMillis);
      systemConfigWithProperties.setIgnoreNodeSet(configLoadService.getIgnoreNodeSet(""));
      systemConfigWithProperties.setSelectIgnoreCompare(
          Boolean.valueOf(configLoadService.getCompareSelectIgnoreCompare("true")));
      systemConfigWithProperties.setOnlyCompareCoincidentColumn(
          Boolean.valueOf(configLoadService.getCompareOnlyCompareCoincidentColumn("true")));
      systemConfigWithProperties.setUuidIgnore(
          Boolean.valueOf(configLoadService.getCompareUuidIgnore("true")));
      systemConfigWithProperties.setIpIgnore(
          Boolean.valueOf(configLoadService.getCompareIpIgnore("true")));
    } catch (RuntimeException e) {
      LOGGER.error("getCompareIgnoredTimePrecisionMillis error", e);
    }
    return systemConfigWithProperties;
  }
}
