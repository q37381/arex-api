package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `replay_schedule_config` table (whole-document JSON in
 * {@code doc}, with the unique {@code app_id} promoted for lookup and delete).
 */
@Mapper
public interface ScheduleMapper {

  String COLUMNS = "id, app_id, doc, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `replay_schedule_config`")
  List<ScheduleEntity> selectAll();

  @Select("SELECT " + COLUMNS + " FROM `replay_schedule_config` WHERE app_id = #{appId}")
  List<ScheduleEntity> selectByAppId(@Param("appId") String appId);

  @Insert("INSERT INTO `replay_schedule_config` (" + COLUMNS + ") VALUES (#{e.id}, #{e.appId}, "
      + "#{e.doc}, #{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") ScheduleEntity e);

  @Update("UPDATE `replay_schedule_config` SET doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") ScheduleEntity e);

  @Delete("DELETE FROM `replay_schedule_config` WHERE app_id = #{appId}")
  int deleteByAppId(@Param("appId") String appId);
}
