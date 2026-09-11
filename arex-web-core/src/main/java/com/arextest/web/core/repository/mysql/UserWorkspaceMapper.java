package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `user_workspace` table (mongo UserWorkspace collection).
 */
@Mapper
public interface UserWorkspaceMapper {

  String COLUMNS = "id, user_name, workspace_id, role, status, token, "
      + "data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `user_workspace` WHERE user_name = #{userName} "
      + "AND workspace_id = #{workspaceId}")
  UserWorkspaceEntity selectByUserAndWorkspace(@Param("userName") String userName,
      @Param("workspaceId") String workspaceId);

  @Insert("<script>INSERT INTO `user_workspace` (" + COLUMNS + ") VALUES "
      + "(#{id}, #{userName}, #{workspaceId}, #{role}, #{status}, #{token}, "
      + "#{dataChangeCreateTime}, #{dataChangeUpdateTime}) "
      + "ON DUPLICATE KEY UPDATE role = VALUES(role), status = VALUES(status), "
      + "token = VALUES(token), data_change_update_time = VALUES(data_change_update_time)</script>")
  int upsert(UserWorkspaceEntity entity);

  @Select("<script>SELECT COUNT(*) FROM `user_workspace` WHERE user_name = #{userName} "
      + "AND workspace_id = #{workspaceId} AND token = #{token} "
      + "AND data_change_update_time &gt; #{minTime}</script>")
  long countVerify(@Param("userName") String userName, @Param("workspaceId") String workspaceId,
      @Param("token") String token, @Param("minTime") Long minTime);

  @Select("SELECT " + COLUMNS + " FROM `user_workspace` WHERE user_name = #{userName} "
      + "AND status = #{status}")
  List<UserWorkspaceEntity> selectByUserAndStatus(@Param("userName") String userName,
      @Param("status") Integer status);

  @Select("SELECT " + COLUMNS + " FROM `user_workspace` WHERE workspace_id = #{workspaceId}")
  List<UserWorkspaceEntity> selectByWorkspaceId(@Param("workspaceId") String workspaceId);

  @Delete("DELETE FROM `user_workspace` WHERE user_name = #{userName} "
      + "AND workspace_id = #{workspaceId}")
  int deleteByUserAndWorkspace(@Param("userName") String userName,
      @Param("workspaceId") String workspaceId);

  @Delete("DELETE FROM `user_workspace` WHERE workspace_id = #{workspaceId}")
  int deleteByWorkspaceId(@Param("workspaceId") String workspaceId);
}
