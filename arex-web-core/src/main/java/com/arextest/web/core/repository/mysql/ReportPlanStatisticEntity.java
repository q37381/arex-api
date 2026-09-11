package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `report_plan_statistic` table. The collection extends
 * ModelBase (id / dataChangeCreateTime / dataChangeUpdateTime) and carries many
 * scalar fields plus two tag maps; the frequently filtered / counted / sorted
 * keys (planId, appId, targetImageId, dataChangeCreateTime) are promoted to
 * columns and the full document is kept as JSON in {@code doc}.
 */
@Data
public class ReportPlanStatisticEntity {

  private String id;
  private String planId;
  private String appId;
  private String targetImageId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
