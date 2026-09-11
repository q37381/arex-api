package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat row of the `fs_trace_log` table (mongo FSTraceLog collection). The
 * node / items columns keep the zstd-compressed base64 payloads produced by
 * {@link com.arextest.web.model.mapper.FSTraceLogMapper}, so they are stored
 * verbatim here and decoded by the same mapper on read.
 */
@Data
public class FSTraceLogEntity {

  private String id;
  private String workspaceId;
  private Integer traceType;
  private String userName;
  private String infoId;
  private String parentId;
  private String node;
  private String items;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
