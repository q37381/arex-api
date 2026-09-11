package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat row of the `fs_tree` table (mongo FSTree collection). roots is the whole
 * workspace file-system tree (List&lt;FSNode&gt;), persisted as a JSON document
 * column because it is deeply nested and only ever read/written as a unit.
 */
@Data
public class FSTreeEntity {

  private String id;
  private String workspaceName;
  private String userName;
  private String roots;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
