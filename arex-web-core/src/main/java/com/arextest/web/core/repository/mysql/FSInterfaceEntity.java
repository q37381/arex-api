package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Row of the `fs_interface` table (mongo FSInterface collection). The interface
 * has ~10 deeply nested sub documents (address, body, scripts, headers, params,
 * auth, customTags, labelIds ...), so the full collection is persisted as one
 * JSON `doc` column, while the few queried fields (workspaceId, parentId, name)
 * are promoted to indexed key columns.
 */
@Data
public class FSInterfaceEntity {

  private String id;
  private String workspaceId;
  private String parentId;
  private String name;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
