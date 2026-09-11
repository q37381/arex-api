package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `environment` table. The mongo collection nests a
 * {@code List<KeyValuePairDao>}, so only the query keys ({@code id},
 * {@code workspaceId}) are promoted to columns and the full document is kept as
 * JSON in {@code doc}.
 */
@Data
public class EnvironmentEntity {

  private String id;
  private String workspaceId;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
