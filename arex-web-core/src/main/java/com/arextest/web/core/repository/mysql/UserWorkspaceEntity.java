package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat relational row of the `user_workspace` table (mongo UserWorkspace
 * collection). (user_name, workspace_id) is unique, mirroring the mongo compound
 * query key.
 */
@Data
public class UserWorkspaceEntity {

  private String id;
  private String userName;
  private String workspaceId;
  private Integer role;
  private Integer status;
  private String token;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
