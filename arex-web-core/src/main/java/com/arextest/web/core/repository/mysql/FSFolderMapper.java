package com.arextest.web.core.repository.mysql;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `fs_folder` table (mongo FSFolder collection).
 */
@Mapper
public interface FSFolderMapper {

  String COLUMNS = "id, workspace_id, parent_id, name, parent_node_type, custom_tags, "
      + "data_change_create_time, data_change_update_time";

  @Insert("<script>INSERT INTO `fs_folder` (" + COLUMNS + ") VALUES (#{id}, #{workspaceId}, "
      + "#{parentId}, #{name}, #{parentNodeType}, #{customTags}, #{dataChangeCreateTime}, "
      + "#{dataChangeUpdateTime}) ON DUPLICATE KEY UPDATE "
      + "workspace_id = VALUES(workspace_id), parent_id = VALUES(parent_id), "
      + "name = VALUES(name), parent_node_type = VALUES(parent_node_type), "
      + "custom_tags = VALUES(custom_tags), "
      + "data_change_update_time = VALUES(data_change_update_time)</script>")
  int upsert(FSFolderEntity entity);

  @Select("SELECT " + COLUMNS + " FROM `fs_folder` WHERE id = #{id}")
  FSFolderEntity selectById(@Param("id") String id);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_folder` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  List<FSFolderEntity> selectByIds(@Param("ids") Collection<String> ids);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_folder` WHERE workspace_id = #{workspaceId} "
      + "<if test='name != null'>AND name LIKE CONCAT('%', #{name}, '%')</if> "
      + "<if test='pageSize != null'>LIMIT #{pageSize}</if></script>")
  List<FSFolderEntity> selectByWorkspace(@Param("workspaceId") String workspaceId,
      @Param("name") String name, @Param("pageSize") Integer pageSize);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_folder` WHERE parent_id IN "
      + "<foreach collection='parentIds' item='pid' open='(' separator=',' close=')'>#{pid}"
      + "</foreach></script>")
  List<FSFolderEntity> selectByParentIds(@Param("parentIds") Collection<String> parentIds);

  @Delete("DELETE FROM `fs_folder` WHERE id = #{id}")
  int deleteById(@Param("id") String id);

  @Delete("<script>DELETE FROM `fs_folder` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  int deleteByIds(@Param("ids") Collection<String> ids);
}
