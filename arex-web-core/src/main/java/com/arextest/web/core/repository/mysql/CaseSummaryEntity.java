package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `case_summary` table. The mongo collection nests a
 * {@code List<DiffDetailDao>}, so only the upsert / query keys (planId,
 * planItemId, recordId) are promoted to columns and the full document is kept as
 * JSON in {@code doc}.
 */
@Data
public class CaseSummaryEntity {

  private String id;
  private String planId;
  private String planItemId;
  private String recordId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
