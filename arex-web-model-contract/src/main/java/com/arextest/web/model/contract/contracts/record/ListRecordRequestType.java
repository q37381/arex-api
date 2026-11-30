package com.arextest.web.model.contract.contracts.record;

import java.util.Map;
import lombok.Data;

@Data
public class ListRecordRequestType {

  private String appId;
  private String operationName;
  private String operationType;
  private Integer pageSize;
  private Integer pageIndex;
  private Long beginTime;
  private Long endTime;
  /**
   * filter the recorded cases by the tags written when recording
   */
  private Map<String, String> tags;
}
