package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `manual_report_case` table (whole-document JSON in
 * {@code doc}, with planItemId and diffResultCode promoted to columns). Covers
 * the batch insert of report cases, lookup by id set, and the per-id update
 * used when a manual case result is saved.
 */
@Mapper
public interface ManualReportCaseMapper {

  String COLUMNS = "id, plan_item_id, diff_result_code, doc, data_change_create_time, "
      + "data_change_update_time";

  @Insert("<script>INSERT INTO `manual_report_case` (" + COLUMNS + ") VALUES "
      + "<foreach collection='list' item='e' separator=','>"
      + "(#{e.id}, #{e.planItemId}, #{e.diffResultCode}, #{e.doc}, #{e.dataChangeCreateTime}, "
      + "#{e.dataChangeUpdateTime})</foreach></script>")
  int insertBatch(@Param("list") List<ManualReportCaseEntity> list);

  @Select("<script>SELECT " + COLUMNS + " FROM `manual_report_case` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  List<ManualReportCaseEntity> selectByIds(@Param("ids") List<String> ids);

  @Select("SELECT " + COLUMNS + " FROM `manual_report_case` WHERE id = #{id}")
  ManualReportCaseEntity selectById(@Param("id") String id);

  @Update("UPDATE `manual_report_case` SET doc = #{e.doc}, "
      + "plan_item_id = #{e.planItemId}, diff_result_code = #{e.diffResultCode}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") ManualReportCaseEntity e);
}
