package com.arextest.web.core.repository.mysql;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `fs_tree` table (mongo FSTree collection).
 */
@Mapper
public interface FSTreeMapper {

  String COLUMNS =
      "id, workspace_name, user_name, roots, data_change_create_time, data_change_update_time";

  @Insert("<script>INSERT INTO `fs_tree` (" + COLUMNS + ") VALUES (#{id}, #{workspaceName}, "
      + "#{userName}, #{roots}, #{dataChangeCreateTime}, #{dataChangeUpdateTime}) "
      + "ON DUPLICATE KEY UPDATE workspace_name = VALUES(workspace_name), "
      + "user_name = VALUES(user_name), roots = VALUES(roots), "
      + "data_change_update_time = VALUES(data_change_update_time)</script>")
  int upsert(FSTreeEntity entity);

  @Select("SELECT " + COLUMNS + " FROM `fs_tree` WHERE id = #{id}")
  FSTreeEntity selectById(@Param("id") String id);

  @Select("<script>SELECT " + COLUMNS + " FROM `fs_tree` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  List<FSTreeEntity> selectByIds(@Param("ids") Collection<String> ids);

  @Delete("DELETE FROM `fs_tree` WHERE id = #{id}")
  int deleteById(@Param("id") String id);
}
