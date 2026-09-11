package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `report_plan_item_statistic` table. The mongo
 * collection nests three count maps ({@code cases}, {@code failCases},
 * {@code errorCases}) that mongo mutates with atomic {@code inc}, and it does
 * not extend ModelBase, so an id and the timestamps are supplied here, the two
 * lookup keys (planItemId, planId) are promoted to columns, and the full
 * document is kept as JSON in {@code doc}.
 */
@Data
public class ReportPlanItemStatisticEntity {

  private String id;
  private String planItemId;
  private String planId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
