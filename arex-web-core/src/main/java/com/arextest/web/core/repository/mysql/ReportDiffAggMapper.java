package com.arextest.web.core.repository.mysql;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `report_diff_agg_statistic` table (whole-document JSON in
 * {@code doc}). The three-column lookup uses {@code <=>} so that a null
 * categoryName / operationName matches a stored null exactly like mongo's
 * {@code Criteria.is(null)}.
 */
@Mapper
public interface ReportDiffAggMapper {

  String COLUMNS = "id, plan_id, plan_item_id, category_name, operation_name, doc, "
      + "data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `report_diff_agg_statistic` "
      + "WHERE plan_item_id <=> #{planItemId} AND category_name <=> #{categoryName} "
      + "AND operation_name <=> #{operationName} LIMIT 1")
  ReportDiffAggEntity selectByItemCategoryOperation(@Param("planItemId") String planItemId,
      @Param("categoryName") String categoryName, @Param("operationName") String operationName);

  @Insert("INSERT INTO `report_diff_agg_statistic` (" + COLUMNS + ") VALUES (#{e.id}, #{e.planId}, "
      + "#{e.planItemId}, #{e.categoryName}, #{e.operationName}, #{e.doc}, "
      + "#{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") ReportDiffAggEntity e);

  @Update("UPDATE `report_diff_agg_statistic` SET doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") ReportDiffAggEntity e);

  @Delete("DELETE FROM `report_diff_agg_statistic` WHERE plan_id = #{planId}")
  int deleteByPlanId(@Param("planId") String planId);
}
