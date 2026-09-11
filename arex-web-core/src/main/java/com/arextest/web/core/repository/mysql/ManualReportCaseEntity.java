package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `manual_report_case` table (mongo ManualReportCase
 * collection). The nested body / auth / scripts / key-value lists are kept as
 * JSON in {@code doc}; planItemId (logical FK) and diffResultCode (updated by
 * saveManualReportCaseResult) are promoted to columns.
 */
@Data
public class ManualReportCaseEntity {

  private String id;
  private String planItemId;
  private Integer diffResultCode;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
