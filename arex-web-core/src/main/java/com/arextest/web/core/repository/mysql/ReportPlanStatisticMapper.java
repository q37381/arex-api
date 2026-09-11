package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `report_plan_statistic` table (whole-document JSON in
 * {@code doc}). planId is the upsert / lookup key; appId, targetImageId and
 * dataChangeCreateTime are promoted so the dashboard count / paging / range
 * queries stay in SQL. The dynamic-field mongo aggregations are reproduced in
 * memory by the repository over {@code selectAll} / {@code
 * selectByDataCreateTimeBetween}.
 */
@Mapper
public interface ReportPlanStatisticMapper {

  String COLUMNS = "id, plan_id, app_id, target_image_id, doc, data_change_create_time, "
      + "data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `report_plan_statistic` WHERE plan_id = #{planId} LIMIT 1")
  ReportPlanStatisticEntity selectByPlanId(@Param("planId") String planId);

  @Select("SELECT " + COLUMNS + " FROM `report_plan_statistic`")
  List<ReportPlanStatisticEntity> selectAll();

  @Select("SELECT " + COLUMNS + " FROM `report_plan_statistic` "
      + "WHERE data_change_create_time >= #{start} AND data_change_create_time <= #{end}")
  List<ReportPlanStatisticEntity> selectByDataCreateTimeBetween(@Param("start") long start,
      @Param("end") long end);

  @Select("SELECT COUNT(*) FROM `report_plan_statistic`")
  long countAll();

  @Select("SELECT COUNT(*) FROM `report_plan_statistic` WHERE app_id = #{appId}")
  long countByAppId(@Param("appId") String appId);

  @Select("<script>SELECT " + COLUMNS + " FROM `report_plan_statistic` <where>"
      + "<if test='planId != null'>AND plan_id = #{planId}</if>"
      + "<if test='appId != null'>AND app_id = #{appId}</if>"
      + "<if test='targetImageId != null'>AND target_image_id = #{targetImageId}</if>"
      + "</where>ORDER BY plan_id DESC LIMIT #{offset}, #{limit}</script>")
  List<ReportPlanStatisticEntity> selectPage(@Param("planId") String planId,
      @Param("appId") String appId, @Param("targetImageId") String targetImageId,
      @Param("offset") int offset, @Param("limit") int limit);

  @Select("<script>SELECT COUNT(*) FROM `report_plan_statistic` <where>"
      + "<if test='planId != null'>AND plan_id = #{planId}</if>"
      + "<if test='appId != null'>AND app_id = #{appId}</if>"
      + "<if test='targetImageId != null'>AND target_image_id = #{targetImageId}</if>"
      + "</where></script>")
  long countPage(@Param("planId") String planId, @Param("appId") String appId,
      @Param("targetImageId") String targetImageId);

  @Insert("INSERT INTO `report_plan_statistic` (" + COLUMNS + ") VALUES (#{e.id}, #{e.planId}, "
      + "#{e.appId}, #{e.targetImageId}, #{e.doc}, #{e.dataChangeCreateTime}, "
      + "#{e.dataChangeUpdateTime})")
  int insert(@Param("e") ReportPlanStatisticEntity e);

  @Update("UPDATE `report_plan_statistic` SET plan_id = #{e.planId}, app_id = #{e.appId}, "
      + "target_image_id = #{e.targetImageId}, doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") ReportPlanStatisticEntity e);

  @Delete("DELETE FROM `report_plan_statistic` WHERE plan_id = #{planId}")
  int deleteByPlanId(@Param("planId") String planId);
}
