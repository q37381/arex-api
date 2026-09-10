package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Shared row shape of the seven {@code ConfigComparison*} tables (the mongo
 * collections extending {@code AbstractComparisonDetails}). The identity /
 * query fields are denormalized into columns, the full collection is stored
 * losslessly in the {@code doc} JSON column, and {@code detailKey} holds the
 * JSON of the repo-specific detail field(s) that take part in the insert
 * de-duplication composite key (appId + operationId + compareConfigType +
 * fsInterfaceId + dependencyId + detail).
 */
@Data
public class ComparisonConfigEntity {

  private String id;
  private String appId;
  private String operationId;
  private Integer compareConfigType;
  private String fsInterfaceId;
  private String dependencyId;
  private String detailKey;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
