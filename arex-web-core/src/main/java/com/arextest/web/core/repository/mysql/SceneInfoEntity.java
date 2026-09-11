package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `scene_info` table. The mongo collection nests a
 * {@code List<SubSceneInfoDao>} and a {@code Map<String, SubSceneInfoDao>}, so
 * only the query / mutation keys (planId, planItemId, categoryKey, code,
 * reCalculated) are promoted to columns and the full document is kept as JSON in
 * {@code doc}.
 */
@Data
public class SceneInfoEntity {

  private String id;
  private String planId;
  private String planItemId;
  private long categoryKey;
  private int code;
  private boolean reCalculated;
  private String doc;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
