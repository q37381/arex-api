package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Row of the `fs_case` table (mongo FSCase collection, which extends
 * FSInterfaceCollection with recordId / inherited). Like the interface, the full
 * case is persisted as one JSON `doc` column with the queried fields promoted to
 * key columns.
 */
@Data
public class FSCaseEntity {

  private String id;
  private String workspaceId;
  private String parentId;
  private String name;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
