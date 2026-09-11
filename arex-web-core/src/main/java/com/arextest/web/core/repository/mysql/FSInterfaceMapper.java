package com.arextest.web.core.repository.mysql;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `fs_interface` table (mongo FSInterface collection).
 * Label filtering and pageSize are applied in the repository (in memory) so that
 * the limit is taken after the label criteria, exactly like the mongo query.
 */
@Mapper
public interface FSInterfaceMapper {

  String COLUMNS =
      "id, workspace_id, parent_id, name, doc, data_change_create_time, data_change_update_time";

  @Insert("<script>INSERT INTO `fs_interface` (" + COLUMNS + ") VALUES (#{id}, #{workspaceId}, "
      + "#{parentId}, #{name}, #{doc}, #{dataChangeCreateTime}, #{dataChangeUpdateTime}) "
      + "ON DUPLICATE KEY UPDATE workspace_id = VALUES(workspace_id), "
      + "parent_id = VALUES(parent_id), name = VALUES(name), doc = VALUES(doc), "
      + "data_change_update_time = VALUES(data_change_update_time)</script>")
  int upsert(FSInterfaceEntity entity);

  @Select("SELECT " + COLUMNS + " FROM `fs_interface` WHERE id = #{id}")
  FSInterfaceEntity selectById(@Param("id") String id);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_interface` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  List<FSInterfaceEntity> selectByIds(@Param("ids") Collection<String> ids);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_interface` WHERE workspace_id = #{workspaceId} "
      + "<if test='name != null'>AND name LIKE CONCAT('%', #{name}, '%')</if></script>")
  List<FSInterfaceEntity> selectByWorkspace(@Param("workspaceId") String workspaceId,
      @Param("name") String name);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_interface` WHERE parent_id IN "
      + "<foreach collection='parentIds' item='pid' open='(' separator=',' close=')'>#{pid}"
      + "</foreach></script>")
  List<FSInterfaceEntity> selectByParentIds(@Param("parentIds") Collection<String> parentIds);

  @Delete("DELETE FROM `fs_interface` WHERE id = #{id}")
  int deleteById(@Param("id") String id);

  @Delete("<script>DELETE FROM `fs_interface` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  int deleteByIds(@Param("ids") Collection<String> ids);
}
