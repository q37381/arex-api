package com.arextest.web.model.contract.contracts.config;

import com.arextest.config.model.dto.record.DynamicClassConfiguration;
import com.arextest.config.model.dto.system.CompareGlobalDefault;
import com.arextest.config.model.dto.system.RecordGlobalDefault;
import com.arextest.config.model.dto.system.ReplayGlobalDefault;
import java.util.List;
import lombok.Data;

/**
 * The bundle of globally configurable default values for recording / dynamic class / replay /
 * comparison. A null category (or a null field within a category) means "not configured" and falls
 * back to the built-in YAML default at resolution time.
 */
@Data
public class GlobalDefaultConfigType {

  private RecordGlobalDefault recordGlobalDefault;
  private List<DynamicClassConfiguration> dynamicClassGlobalDefault;
  private ReplayGlobalDefault replayGlobalDefault;
  private CompareGlobalDefault compareGlobalDefault;
}
