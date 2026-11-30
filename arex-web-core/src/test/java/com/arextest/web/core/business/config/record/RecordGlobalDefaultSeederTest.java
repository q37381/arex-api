package com.arextest.web.core.business.config.record;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.arextest.config.model.dto.application.ApplicationConfiguration;
import com.arextest.config.model.dto.record.ServiceCollectConfiguration;
import com.arextest.config.model.dto.system.RecordGlobalDefault;
import com.arextest.config.repository.ConfigRepositoryProvider;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class RecordGlobalDefaultSeederTest {

  @SuppressWarnings("unchecked")
  private final ConfigRepositoryProvider<ApplicationConfiguration> applicationRepository =
      mock(ConfigRepositoryProvider.class);

  @SuppressWarnings("unchecked")
  private final ConfigRepositoryProvider<ServiceCollectConfiguration> serviceCollectRepository =
      mock(ConfigRepositoryProvider.class);

  private RecordGlobalDefaultSeeder seeder;

  @BeforeEach
  public void setUp() throws Exception {
    seeder = new RecordGlobalDefaultSeeder();
    inject("applicationRepository", applicationRepository);
    inject("serviceCollectRepository", serviceCollectRepository);
  }

  private void inject(String fieldName, Object value) throws Exception {
    Field field = RecordGlobalDefaultSeeder.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    field.set(seeder, value);
  }

  @Test
  public void fillsBlankFieldsAndKeepsApplicationValues() {
    when(applicationRepository.list()).thenReturn(
        Collections.singletonList(application("app-1")));
    ServiceCollectConfiguration existing = new ServiceCollectConfiguration();
    existing.setAppId("app-1");
    existing.setSampleRate(3);
    existing.setAllowDayOfWeeks(0);
    existing.setAllowTimeOfDayFrom("");
    existing.setAllowTimeOfDayTo(null);
    when(serviceCollectRepository.listBy("app-1")).thenReturn(
        Collections.singletonList(existing));
    when(serviceCollectRepository.update(any())).thenReturn(true);

    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setSampleRate(9);
    global.setAllowDayOfWeeks(127);
    global.setAllowTimeOfDayFrom("00:01");
    global.setAllowTimeOfDayTo("23:59");
    global.setRecordMachineCountLimit(2);
    global.setExcludeServiceOperationSet(new HashSet<>(Arrays.asList("/health")));
    global.setIncludeServiceOperations("a,b");

    assertEquals(1, seeder.seed(global));

    ArgumentCaptor<ServiceCollectConfiguration> captor =
        ArgumentCaptor.forClass(ServiceCollectConfiguration.class);
    verify(serviceCollectRepository).update(captor.capture());
    ServiceCollectConfiguration saved = captor.getValue();
    // already configured on the application: untouched
    assertEquals(3, saved.getSampleRate());
    // blank on the application: filled from the global default
    assertEquals(127, saved.getAllowDayOfWeeks());
    assertEquals("00:01", saved.getAllowTimeOfDayFrom());
    assertEquals("23:59", saved.getAllowTimeOfDayTo());
    assertEquals(Integer.valueOf(2), saved.getRecordMachineCountLimit());
    assertTrue(saved.getExcludeServiceOperationSet().contains("/health"));
    assertEquals("a,b", saved.getExtendField().get("includeServiceOperations"));
  }

  @Test
  public void unlimitedSampleRateIsAnExplicitValue() {
    when(applicationRepository.list()).thenReturn(
        Collections.singletonList(application("app-1")));
    ServiceCollectConfiguration existing = new ServiceCollectConfiguration();
    existing.setAppId("app-1");
    // -1 means unlimited recording rate, it must not be treated as not configured
    existing.setSampleRate(-1);
    when(serviceCollectRepository.listBy("app-1")).thenReturn(
        Collections.singletonList(existing));

    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setSampleRate(9);

    assertEquals(0, seeder.seed(global));
    verify(serviceCollectRepository, never()).update(any());
  }

  @Test
  public void seedsUnlimitedSampleRate() {
    when(applicationRepository.list()).thenReturn(
        Collections.singletonList(application("app-1")));
    ServiceCollectConfiguration existing = new ServiceCollectConfiguration();
    existing.setAppId("app-1");
    existing.setSampleRate(0);
    when(serviceCollectRepository.listBy("app-1")).thenReturn(
        Collections.singletonList(existing));
    when(serviceCollectRepository.update(any())).thenReturn(true);

    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setSampleRate(-1);

    assertEquals(1, seeder.seed(global));
    ArgumentCaptor<ServiceCollectConfiguration> captor =
        ArgumentCaptor.forClass(ServiceCollectConfiguration.class);
    verify(serviceCollectRepository).update(captor.capture());
    assertEquals(-1, captor.getValue().getSampleRate());
  }

  @Test
  public void keepsExistingExclusionAndInclude() {
    when(applicationRepository.list()).thenReturn(
        Collections.singletonList(application("app-1")));
    ServiceCollectConfiguration existing = new ServiceCollectConfiguration();
    existing.setAppId("app-1");
    existing.setSampleRate(1);
    existing.setAllowDayOfWeeks(127);
    existing.setAllowTimeOfDayFrom("00:01");
    existing.setAllowTimeOfDayTo("23:59");
    existing.setRecordMachineCountLimit(1);
    existing.setExcludeServiceOperationSet(new HashSet<>(Arrays.asList("/own")));
    existing.setExtendField(new HashMap<>(
        Collections.singletonMap("includeServiceOperations", "own")));
    when(serviceCollectRepository.listBy("app-1")).thenReturn(
        Collections.singletonList(existing));

    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setExcludeServiceOperationSet(new HashSet<>(Arrays.asList("/global")));
    global.setIncludeServiceOperations("global");

    assertEquals(0, seeder.seed(global));
    verify(serviceCollectRepository, never()).update(any());
  }

  @Test
  public void skipsApplicationWithoutRecordRow() {
    when(applicationRepository.list()).thenReturn(
        Collections.singletonList(application("app-1")));
    when(serviceCollectRepository.listBy("app-1")).thenReturn(Collections.emptyList());

    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setSampleRate(9);

    assertEquals(0, seeder.seed(global));
    verify(serviceCollectRepository, never()).update(any());
  }

  @Test
  public void ignoresEmptyGlobal() {
    RecordGlobalDefault global = new RecordGlobalDefault();
    global.setExcludeServiceOperationSet(Collections.emptySet());
    assertEquals(0, seeder.seed(global));
    assertEquals(0, seeder.seed(null));
    verify(applicationRepository, never()).list();
  }

  private ApplicationConfiguration application(String appId) {
    ApplicationConfiguration configuration = new ApplicationConfiguration();
    configuration.setAppId(appId);
    return configuration;
  }
}
