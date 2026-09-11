package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `report_plan_item_statistic` table (whole-document JSON in
 * {@code doc}). planItemId is the upsert key (mongo's findAndModify locates by
 * it) and planId drives the by-plan queries / deletes.
 */
@Mapper
public interface ReportPlanItemStatisticMapper {

  String COLUMNS =
      "id, plan_item_id, plan_id, doc, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `report_plan_item_statistic` "
      + "WHERE plan_item_id = #{planItemId} LIMIT 1")
  ReportPlanItemStatisticEntity selectByPlanItemId(@Param("planItemId") String planItemId);

  @Select("<script>SELECT " + COLUMNS + " FROM `report_plan_item_statistic` WHERE plan_item_id IN "
      + "<foreach collection='planItemIds' item='piid' open='(' separator=',' close=')'>#{piid}"
      + "</foreach></script>")
  List<ReportPlanItemStatisticEntity> selectByPlanItemIds(
      @Param("planItemIds") List<String> planItemIds);

  @Select("SELECT " + COLUMNS + " FROM `report_plan_item_statistic` WHERE plan_id = #{planId}")
  List<ReportPlanItemStatisticEntity> selectByPlanId(@Param("planId") String planId);

  @Select("<script>SELECT " + COLUMNS + " FROM `report_plan_item_statistic` WHERE plan_id IN "
      + "<foreach collection='planIds' item='pid' open='(' separator=',' close=')'>#{pid}"
      + "</foreach></script>")
  List<ReportPlanItemStatisticEntity> selectByPlanIds(@Param("planIds") List<String> planIds);

  @Select("<script>SELECT " + COLUMNS + " FROM `report_plan_item_statistic` <where>"
      + "<if test='planId != null'>AND plan_id = #{planId}</if>"
      + "<if test='planItemId != null'>AND plan_item_id = #{planItemId}</if>"
      + "</where></script>")
  List<ReportPlanItemStatisticEntity> selectByPlanIdAndPlanItemId(@Param("planId") String planId,
      @Param("planItemId") String planItemId);

  @Insert("INSERT INTO `report_plan_item_statistic` (" + COLUMNS + ") VALUES (#{e.id}, "
      + "#{e.planItemId}, #{e.planId}, #{e.doc}, #{e.dataChangeCreateTime}, "
      + "#{e.dataChangeUpdateTime})")
  int insert(@Param("e") ReportPlanItemStatisticEntity e);

  @Update("UPDATE `report_plan_item_statistic` SET plan_item_id = #{e.planItemId}, "
      + "plan_id = #{e.planId}, doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") ReportPlanItemStatisticEntity e);

  @Delete("DELETE FROM `report_plan_item_statistic` WHERE plan_id = #{planId}")
  int deleteByPlanId(@Param("planId") String planId);

  @Delete("<script>DELETE FROM `report_plan_item_statistic` WHERE plan_item_id IN "
      + "<foreach collection='planItemIds' item='piid' open='(' separator=',' close=')'>#{piid}"
      + "</foreach></script>")
  int deleteByPlanItemIds(@Param("planItemIds") List<String> planItemIds);
}
