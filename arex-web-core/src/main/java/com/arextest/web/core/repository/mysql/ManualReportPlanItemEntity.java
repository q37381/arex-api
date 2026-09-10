package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `ManualReportPlanItem` table (mongo
 * ManualReportPlanItem collection). planId is promoted as the logical FK; the
 * nested testAddress lives in the JSON {@code doc}.
 */
@Data
public class ManualReportPlanItemEntity {

  private String id;
  private String planId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
