package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `replay_schedule_config` table. The mongo collection
 * mixes scalars with a {@code Set<String>} targetEnv and a serialized
 * excludeOperationMap, so only {@code appId} (the unique query/update key) is
 * promoted to a column and the full document is kept as JSON in {@code doc}.
 */
@Data
public class ScheduleEntity {

  private String id;
  private String appId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
