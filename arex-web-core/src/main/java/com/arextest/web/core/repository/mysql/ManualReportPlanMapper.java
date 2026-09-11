package com.arextest.web.core.repository.mysql;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * MyBatis mapper of the `manual_report_plan` table (whole-document JSON in
 * {@code doc}). arex-api only inserts a plan when a manual report is
 * initialised.
 */
@Mapper
public interface ManualReportPlanMapper {

  String COLUMNS = "id, doc, data_change_create_time, data_change_update_time";

  @Insert("INSERT INTO `manual_report_plan` (" + COLUMNS + ") VALUES (#{e.id}, #{e.doc}, "
      + "#{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") ManualReportPlanEntity e);
}
