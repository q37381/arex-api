package com.arextest.web.core.repository.mysql;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * MyBatis mapper of the `manual_report_plan_item` table (whole-document JSON in
 * {@code doc}, planId promoted as the logical FK). arex-api only inserts plan
 * items when a manual report is initialised.
 */
@Mapper
public interface ManualReportPlanItemMapper {

  String COLUMNS = "id, plan_id, doc, data_change_create_time, data_change_update_time";

  @Insert("INSERT INTO `manual_report_plan_item` (" + COLUMNS + ") VALUES (#{e.id}, #{e.planId}, "
      + "#{e.doc}, #{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") ManualReportPlanItemEntity e);
}
