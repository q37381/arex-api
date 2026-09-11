package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat row of the `fs_folder` table (mongo FSFolder collection). customTags is a
 * mongo Map sub document, persisted as a JSON text column.
 */
@Data
public class FSFolderEntity {

  private String id;
  private String workspaceId;
  private String parentId;
  private String name;
  private Integer parentNodeType;
  private String customTags;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
