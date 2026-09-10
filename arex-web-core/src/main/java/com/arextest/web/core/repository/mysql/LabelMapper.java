package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dao.mongodb.LabelCollection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `Label` table (flat: labelName + color + workspaceId).
 * The row is the mongo collection itself. {@code id} is the upsert key; the
 * create time is preserved on update (mirroring mongo's save which never
 * rewrites an already-stored creation timestamp).
 */
@Mapper
public interface LabelMapper {

  String COLUMNS =
      "id, label_name, color, workspace_id, data_change_create_time, data_change_update_time";

  @Insert("INSERT INTO `Label` (" + COLUMNS + ") VALUES (#{id}, #{labelName}, #{color}, "
      + "#{workspaceId}, #{dataChangeCreateTime}, #{dataChangeUpdateTime}) "
      + "ON DUPLICATE KEY UPDATE label_name = VALUES(label_name), color = VALUES(color), "
      + "workspace_id = VALUES(workspace_id), "
      + "data_change_update_time = VALUES(data_change_update_time)")
  int upsertById(LabelCollection collection);

  @Delete("DELETE FROM `Label` WHERE id = #{id}")
  int deleteById(@Param("id") String id);

  @Select("SELECT " + COLUMNS + " FROM `Label` WHERE workspace_id = #{workspaceId} "
      + "OR workspace_id IS NULL")
  List<LabelCollection> selectByWorkspaceId(@Param("workspaceId") String workspaceId);
}
