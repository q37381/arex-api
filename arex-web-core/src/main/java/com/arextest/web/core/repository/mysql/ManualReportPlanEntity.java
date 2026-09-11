package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `manual_report_plan` table (mongo ManualReportPlan
 * collection). Only the id is queried, so the full document is kept as JSON in
 * {@code doc}.
 */
@Data
public class ManualReportPlanEntity {

  private String id;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
