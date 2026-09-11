package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `report_diff_agg_statistic` table. The mongo collection
 * is schemaless about id/time (it does not extend ModelBase) and nests two levels
 * of maps ({@code differences}, {@code diffCaseCounts}), so the lookup keys
 * (planId, planItemId, categoryName, operationName) are promoted to columns, an
 * id and the timestamps are supplied here, and the full document is kept as JSON
 * in {@code doc}.
 */
@Data
public class ReportDiffAggEntity {

  private String id;
  private String planId;
  private String planItemId;
  private String categoryName;
  private String operationName;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
