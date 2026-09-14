package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dto.CompareResultDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the {@code replay_compare_result} table, read (and lightly
 * updated) by arex-api. The column layout mirrors the arex-schedule DDL that
 * owns the writes; see {@link ReplayCompareResultEntity}. arex-api never inserts
 * here, so this mapper only exposes reads plus the {@code diffResultCode}
 * update used by {@code updateResults}.
 *
 * <p>{@code LIGHT_COLUMNS} drops the heavy {@code base_msg}/{@code test_msg}/
 * {@code logs} payloads, reproducing the mongo projection of
 * {@code findResultWithoutMsg(planItemId)}.
 */
@Mapper
public interface ReplayCompareResultMapper {

  String COLUMNS = "id, plan_id, plan_item_id, case_id, operation_id, service_name, "
      + "category_name, operation_name, replay_id, record_id, record_time, replay_time, "
      + "instance_id, base_msg, test_msg, logs, `ignore`, diff_result_code, data_create_time, "
      + "msg_info, data_change_create_time, data_change_update_time";

  String LIGHT_COLUMNS = "id, plan_id, plan_item_id, case_id, operation_id, service_name, "
      + "category_name, operation_name, replay_id, record_id, record_time, replay_time, "
      + "instance_id, `ignore`, diff_result_code, data_create_time, msg_info, "
      + "data_change_create_time, data_change_update_time";

  @Update("UPDATE replay_compare_result SET diff_result_code = #{diffResultCode} WHERE id = #{id}")
  int updateDiffResultCodeById(@Param("id") String id,
      @Param("diffResultCode") Integer diffResultCode);

  @Select("<script>SELECT COUNT(DISTINCT case_id) FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} "
      + "<if test='keyword != null and keyword != \"\"'>"
      + "AND (record_id = #{keyword} OR replay_id = #{keyword})</if></script>")
  long countDistinctCaseId(@Param("planItemId") String planItemId,
      @Param("keyword") String keyword);

  @Select("<script>SELECT COUNT(*) FROM (SELECT case_id FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} "
      + "<if test='keyword != null and keyword != \"\"'>"
      + "AND (record_id = #{keyword} OR replay_id = #{keyword})</if> "
      + "GROUP BY case_id HAVING MAX(diff_result_code) = #{diffResultCode}) t</script>")
  long countCaseIdWithMaxDiffCode(@Param("planItemId") String planItemId,
      @Param("keyword") String keyword, @Param("diffResultCode") Integer diffResultCode);

  @Select("SELECT " + LIGHT_COLUMNS + " FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId}")
  List<ReplayCompareResultEntity> selectLightByPlanItemId(@Param("planItemId") String planItemId);

  @Select("<script>SELECT case_id AS caseId, record_id AS recordId, replay_id AS replayId, "
      + "MAX(diff_result_code) AS diffResultCode FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} "
      + "<if test='keyword != null and keyword != \"\"'>"
      + "AND (record_id = #{keyword} OR replay_id = #{keyword})</if> "
      + "GROUP BY case_id, record_id, replay_id "
      + "<if test='diffResultCode != null'>HAVING MAX(diff_result_code) = #{diffResultCode}</if> "
      + "ORDER BY MAX(diff_result_code) DESC, MAX(data_change_create_time) DESC "
      + "LIMIT #{offset}, #{limit}</script>")
  List<CompareResultDto> aggregateCaseDiff(@Param("planItemId") String planItemId,
      @Param("keyword") String keyword, @Param("diffResultCode") Integer diffResultCode,
      @Param("offset") int offset, @Param("limit") int limit);

  @Select("SELECT COUNT(*) FROM replay_compare_result WHERE plan_id = #{planId}")
  long countByPlanId(@Param("planId") String planId);

  @Select("SELECT " + COLUMNS + " FROM replay_compare_result WHERE plan_id = #{planId} "
      + "ORDER BY auto_id LIMIT #{offset}, #{limit}")
  List<ReplayCompareResultEntity> selectByPlanIdPaged(@Param("planId") String planId,
      @Param("offset") int offset, @Param("limit") int limit);

  @Select("<script>SELECT COUNT(*) FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} AND record_id = #{recordId} "
      + "<if test='diffResultCodeList != null and diffResultCodeList.size() > 0'>"
      + "AND diff_result_code IN "
      + "<foreach item='code' collection='diffResultCodeList' open='(' separator=',' close=')'>"
      + "#{code}</foreach></if></script>")
  long countDiffMsg(@Param("planItemId") String planItemId, @Param("recordId") String recordId,
      @Param("diffResultCodeList") List<Integer> diffResultCodeList);

  @Select("<script>SELECT " + COLUMNS + " FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} AND record_id = #{recordId} "
      + "<if test='diffResultCodeList != null and diffResultCodeList.size() > 0'>"
      + "AND diff_result_code IN "
      + "<foreach item='code' collection='diffResultCodeList' open='(' separator=',' close=')'>"
      + "#{code}</foreach></if> "
      + "ORDER BY replay_time ASC, record_time ASC LIMIT #{offset}, #{limit}</script>")
  List<ReplayCompareResultEntity> selectDiffMsgPage(@Param("planItemId") String planItemId,
      @Param("recordId") String recordId,
      @Param("diffResultCodeList") List<Integer> diffResultCodeList,
      @Param("offset") int offset, @Param("limit") int limit);

  @Select("SELECT " + COLUMNS + " FROM replay_compare_result WHERE id = #{id}")
  ReplayCompareResultEntity selectById(@Param("id") String id);

  @Select("SELECT " + COLUMNS + " FROM replay_compare_result "
      + "WHERE plan_item_id = #{planItemId} AND record_id = #{recordId}")
  List<ReplayCompareResultEntity> selectByPlanItemAndRecord(
      @Param("planItemId") String planItemId, @Param("recordId") String recordId);

  @Delete("DELETE FROM replay_compare_result WHERE plan_id = #{planId}")
  int deleteByPlanId(@Param("planId") String planId);

  @Select("SELECT COUNT(DISTINCT record_id) FROM replay_compare_result WHERE plan_id = #{planId}")
  int countDistinctRecordIdByPlanId(@Param("planId") String planId);

  @Select("<script>SELECT " + COLUMNS + " FROM replay_compare_result WHERE plan_id = #{planId} "
      + "<if test='planItemIdList != null and planItemIdList.size() > 0'>AND plan_item_id IN "
      + "<foreach item='it' collection='planItemIdList' open='(' separator=',' close=')'>"
      + "#{it}</foreach></if> "
      + "<if test='recordIdList != null and recordIdList.size() > 0'>AND record_id IN "
      + "<foreach item='it' collection='recordIdList' open='(' separator=',' close=')'>"
      + "#{it}</foreach></if> "
      + "<if test='diffResultCodeList != null and diffResultCodeList.size() > 0'>"
      + "AND diff_result_code IN "
      + "<foreach item='it' collection='diffResultCodeList' open='(' separator=',' close=')'>"
      + "#{it}</foreach></if></script>")
  List<ReplayCompareResultEntity> selectByPlanIdAndLists(@Param("planId") String planId,
      @Param("planItemIdList") List<String> planItemIdList,
      @Param("recordIdList") List<String> recordIdList,
      @Param("diffResultCodeList") List<Integer> diffResultCodeList);

  @Select("<script>SELECT " + COLUMNS + " FROM replay_compare_result WHERE "
      + "<foreach item='p' collection='pairs' separator=' OR ' open='(' close=')'>"
      + "(plan_item_id = #{p.planItemId} AND record_id = #{p.recordId})</foreach></script>")
  List<ReplayCompareResultEntity> selectByPlanItemRecordPairs(
      @Param("pairs") List<Map<String, String>> pairs);

  @Select("SELECT " + COLUMNS + " FROM replay_compare_result "
      + "WHERE operation_id = #{operationId} AND category_name = #{categoryName} "
      + "ORDER BY data_change_update_time DESC LIMIT #{limit}")
  List<ReplayCompareResultEntity> selectByOperationIdAndCategory(
      @Param("operationId") String operationId, @Param("categoryName") String categoryName,
      @Param("limit") int limit);

  @Select("SELECT DISTINCT category_name FROM replay_compare_result "
      + "WHERE operation_id = #{operationId}")
  List<String> selectDistinctCategoryByOperationId(@Param("operationId") String operationId);

  @Select("<script>SELECT " + COLUMNS + " FROM replay_compare_result "
      + "WHERE operation_id = #{operationId} AND "
      + "<foreach item='p' collection='pairs' separator=' OR ' open='(' close=')'>"
      + "(operation_name = #{p.operationName} AND category_name = #{p.categoryName})</foreach> "
      + "ORDER BY data_change_update_time DESC</script>")
  List<ReplayCompareResultEntity> selectByOperationIdAndNameTypePairs(
      @Param("operationId") String operationId, @Param("pairs") List<Map<String, String>> pairs);
}
