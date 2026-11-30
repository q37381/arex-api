package com.arextest.web.core.business.config.record;

import com.arextest.config.model.dto.application.ApplicationConfiguration;
import com.arextest.config.model.dto.record.ServiceCollectConfiguration;
import com.arextest.config.model.dto.system.RecordGlobalDefault;
import com.arextest.config.repository.ConfigRepositoryProvider;
import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Copies the global recording defaults into the applications that have not set the corresponding
 * field yet, so the console shows the same values the agent actually applies instead of the bare
 * row stored in {@code config_record_service}.
 *
 * <p>Only blank fields are filled: sample rate / allowed days &lt;= 0, period blank, machine count
 * null or &lt;= 0, exclusion list empty and no {@code includeServiceOperations} in extendField. A
 * field the application already carries (its own value or a value seeded earlier) is never
 * overwritten, so per-application configuration stays authoritative and no data is silently
 * replaced. Applications without a {@code config_record_service} row are skipped on purpose: the
 * storage side seeds them from {@code effectiveGlobal()} the first time the agent loads config.
 */
@Slf4j
@Component
public class RecordGlobalDefaultSeeder {

  private static final String INCLUDE_SERVICE_OPERATIONS = "includeServiceOperations";

  @Resource(name = "applicationConfigurationRepositoryImpl")
  private ConfigRepositoryProvider<ApplicationConfiguration> applicationRepository;

  @Resource(name = "serviceCollectConfigurationRepositoryImpl")
  private ConfigRepositoryProvider<ServiceCollectConfiguration> serviceCollectRepository;

  /**
   * Seed every application that still has blank recording fields.
   *
   * @param global the global default just persisted; null means the category was cleared
   * @return number of applications that received at least one value
   */
  public int seed(RecordGlobalDefault global) {
    if (global == null || !hasAnyValue(global)) {
      return 0;
    }

    List<ApplicationConfiguration> applications;
    try {
      applications = applicationRepository.list();
    } catch (RuntimeException e) {
      LOGGER.error("list applications for record global default seeding failed", e);
      return 0;
    }
    if (CollectionUtils.isEmpty(applications)) {
      return 0;
    }

    int seeded = 0;
    for (ApplicationConfiguration application : applications) {
      String appId = application.getAppId();
      if (StringUtils.isEmpty(appId)) {
        continue;
      }
      try {
        if (seedApplication(appId, global)) {
          seeded++;
        }
      } catch (RuntimeException e) {
        // one broken row must not stop the remaining applications
        LOGGER.error("seed record global default failed, appId:{}", appId, e);
      }
    }
    LOGGER.info("record global default seeded to {} of {} applications", seeded,
        applications.size());
    return seeded;
  }

  private boolean seedApplication(String appId, RecordGlobalDefault global) {
    List<ServiceCollectConfiguration> existing = serviceCollectRepository.listBy(appId);
    if (CollectionUtils.isEmpty(existing)) {
      return false;
    }
    ServiceCollectConfiguration target = existing.get(0);
    target.setAppId(appId);
    boolean changed = false;

    if (isSampleRateConfigured(global.getSampleRate())
        && !isSampleRateConfigured(target.getSampleRate())) {
      target.setSampleRate(global.getSampleRate());
      changed = true;
    }
    if (global.getAllowDayOfWeeks() != null && global.getAllowDayOfWeeks() > 0
        && target.getAllowDayOfWeeks() <= 0) {
      target.setAllowDayOfWeeks(global.getAllowDayOfWeeks());
      changed = true;
    }
    if (StringUtils.isNotEmpty(global.getAllowTimeOfDayFrom())
        && StringUtils.isEmpty(target.getAllowTimeOfDayFrom())) {
      target.setAllowTimeOfDayFrom(global.getAllowTimeOfDayFrom());
      changed = true;
    }
    if (StringUtils.isNotEmpty(global.getAllowTimeOfDayTo())
        && StringUtils.isEmpty(target.getAllowTimeOfDayTo())) {
      target.setAllowTimeOfDayTo(global.getAllowTimeOfDayTo());
      changed = true;
    }
    if (global.getRecordMachineCountLimit() != null && global.getRecordMachineCountLimit() > 0
        && (target.getRecordMachineCountLimit() == null
        || target.getRecordMachineCountLimit() <= 0)) {
      target.setRecordMachineCountLimit(global.getRecordMachineCountLimit());
      changed = true;
    }
    if (CollectionUtils.isNotEmpty(global.getExcludeServiceOperationSet())
        && CollectionUtils.isEmpty(target.getExcludeServiceOperationSet())) {
      target.setExcludeServiceOperationSet(
          new HashSet<>(global.getExcludeServiceOperationSet()));
      changed = true;
    }
    Map<String, String> extendField = target.getExtendField();
    if (StringUtils.isNotEmpty(global.getIncludeServiceOperations())
        && (MapUtils.isEmpty(extendField) || StringUtils.isEmpty(
        extendField.get(INCLUDE_SERVICE_OPERATIONS)))) {
      Map<String, String> merged = extendField == null ? new HashMap<>() : new HashMap<>(extendField);
      merged.put(INCLUDE_SERVICE_OPERATIONS, global.getIncludeServiceOperations());
      target.setExtendField(merged);
      changed = true;
    }

    if (!changed) {
      return false;
    }
    // updating also bumps data_change_update_time, which is what the agent heartbeat watches to
    // reload config, so a seeded value reaches the running agents without waiting for the timer
    boolean updated = serviceCollectRepository.update(target);
    if (!updated) {
      LOGGER.warn("seed record global default was not applied, appId:{}", appId);
    }
    return updated;
  }

  private boolean hasAnyValue(RecordGlobalDefault global) {
    return isSampleRateConfigured(global.getSampleRate())
        || (global.getAllowDayOfWeeks() != null && global.getAllowDayOfWeeks() > 0)
        || StringUtils.isNotEmpty(global.getAllowTimeOfDayFrom())
        || StringUtils.isNotEmpty(global.getAllowTimeOfDayTo())
        || (global.getRecordMachineCountLimit() != null && global.getRecordMachineCountLimit() > 0)
        || CollectionUtils.isNotEmpty(global.getExcludeServiceOperationSet())
        || StringUtils.isNotEmpty(global.getIncludeServiceOperations());
  }

  /**
   * 0 means the sample rate has not been configured(recording stopped), while -1 is a valid value
   * meaning unlimited recording rate.
   */
  private boolean isSampleRateConfigured(Integer sampleRate) {
    return sampleRate != null && sampleRate != 0;
  }
}
