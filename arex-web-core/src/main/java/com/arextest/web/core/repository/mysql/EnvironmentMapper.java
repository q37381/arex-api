package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `Environment` table (whole-document JSON in {@code doc},
 * with {@code workspace_id} promoted for the by-workspace query).
 */
@Mapper
public interface EnvironmentMapper {

  String COLUMNS = "id, workspace_id, doc, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `Environment` WHERE id = #{id}")
  EnvironmentEntity selectById(@Param("id") String id);

  @Select("SELECT " + COLUMNS + " FROM `Environment` WHERE workspace_id = #{workspaceId}")
  List<EnvironmentEntity> selectByWorkspaceId(@Param("workspaceId") String workspaceId);

  @Insert("INSERT INTO `Environment` (" + COLUMNS + ") VALUES (#{e.id}, #{e.workspaceId}, "
      + "#{e.doc}, #{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") EnvironmentEntity e);

  @Update("UPDATE `Environment` SET workspace_id = #{e.workspaceId}, doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") EnvironmentEntity e);

  @Delete("DELETE FROM `Environment` WHERE id = #{id}")
  int deleteById(@Param("id") String id);
}
