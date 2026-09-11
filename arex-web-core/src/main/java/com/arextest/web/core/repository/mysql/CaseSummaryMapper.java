package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `case_summary` table (whole-document JSON in {@code doc},
 * with the upsert / query keys promoted to columns).
 */
@Mapper
public interface CaseSummaryMapper {

  String COLUMNS = "id, plan_id, plan_item_id, record_id, doc, data_change_create_time, "
      + "data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `case_summary` WHERE plan_id = #{planId} "
      + "AND plan_item_id = #{planItemId} AND record_id = #{recordId} LIMIT 1")
  CaseSummaryEntity selectByPlanItemRecord(@Param("planId") String planId,
      @Param("planItemId") String planItemId, @Param("recordId") String recordId);

  @Select("SELECT " + COLUMNS + " FROM `case_summary` WHERE plan_id = #{planId} "
      + "AND plan_item_id = #{planItemId}")
  List<CaseSummaryEntity> selectByPlanItem(@Param("planId") String planId,
      @Param("planItemId") String planItemId);

  @Select("<script>SELECT " + COLUMNS + " FROM `case_summary` WHERE plan_id = #{planId} "
      + "AND plan_item_id = #{planItemId} AND record_id IN "
      + "<foreach collection='recordIds' item='rid' open='(' separator=',' close=')'>#{rid}"
      + "</foreach></script>")
  List<CaseSummaryEntity> selectByPlanItemRecords(@Param("planId") String planId,
      @Param("planItemId") String planItemId, @Param("recordIds") List<String> recordIds);

  @Insert("INSERT INTO `case_summary` (" + COLUMNS + ") VALUES (#{e.id}, #{e.planId}, "
      + "#{e.planItemId}, #{e.recordId}, #{e.doc}, #{e.dataChangeCreateTime}, "
      + "#{e.dataChangeUpdateTime})")
  int insert(@Param("e") CaseSummaryEntity e);

  @Update("UPDATE `case_summary` SET doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") CaseSummaryEntity e);
}
