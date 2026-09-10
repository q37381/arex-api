package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat relational row of the {@code replay_compare_result} table (mongo
 * {@code ReplayCompareResult} collection). This table is <b>owned and written
 * by arex-schedule</b> (see its identical {@code ReplayCompareResultEntity});
 * arex-api only reads it and updates {@code diffResultCode}. The column layout
 * must therefore match the schedule DDL exactly - there is no whole-document
 * {@code doc} column here.
 *
 * <p>{@code baseMsg}/{@code testMsg}/{@code logs} keep the compressed (+
 * encrypted) payload produced upstream; {@code CompareResultMapper.dtoFromDao}
 * decompresses them exactly as in the mongo edition. {@code msgInfo} is a JSON
 * text column bridged to {@code MsgInfoDao}. The mongo {@code dataChangeCreateDate}
 * field is not persisted by the schedule-owned table, so the aggregations that
 * sorted on it use {@code dataChangeCreateTime} instead.
 */
@Data
public class ReplayCompareResultEntity {

  private String id;
  private String planId;
  private String planItemId;
  private String caseId;
  private String operationId;
  private String serviceName;
  private String categoryName;
  private String operationName;
  private String replayId;
  private String recordId;
  private Long recordTime;
  private Long replayTime;
  private String instanceId;
  private String baseMsg;
  private String testMsg;
  private String logs;
  private Boolean ignore;
  private Integer diffResultCode;
  private Long dataCreateTime;
  private String msgInfo;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
