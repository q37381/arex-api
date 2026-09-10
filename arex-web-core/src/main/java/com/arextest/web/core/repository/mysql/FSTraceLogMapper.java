package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `FSTraceLog` table (mongo FSTraceLog collection). The
 * mongo edition only inserts and reads (by id / by workspaceId), mirrored here.
 */
@Mapper
public interface FSTraceLogMapper {

  String COLUMNS = "id, workspace_id, trace_type, user_name, info_id, parent_id, node, items, "
      + "data_change_create_time, data_change_update_time";

  @Insert("INSERT INTO `FSTraceLog` (" + COLUMNS + ") VALUES (#{id}, #{workspaceId}, "
      + "#{traceType}, #{userName}, #{infoId}, #{parentId}, #{node}, #{items}, "
      + "#{dataChangeCreateTime}, #{dataChangeUpdateTime})")
  int insert(FSTraceLogEntity entity);

  @Select("SELECT " + COLUMNS + " FROM `FSTraceLog` WHERE id = #{id}")
  FSTraceLogEntity selectById(@Param("id") String id);

  @Select("SELECT " + COLUMNS + " FROM `FSTraceLog` WHERE workspace_id = #{workspaceId}")
  List<FSTraceLogEntity> selectByWorkspaceId(@Param("workspaceId") String workspaceId);
}
