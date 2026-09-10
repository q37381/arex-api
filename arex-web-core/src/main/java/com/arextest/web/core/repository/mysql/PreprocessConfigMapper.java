package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dao.mongodb.PreprocessConfigCollection;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `PreprocessConfig` table (flat: name + index). The row
 * is the mongo collection itself. {@code name} is the unique upsert key and
 * {@code index} is a MySQL reserved word (backticked).
 */
@Mapper
public interface PreprocessConfigMapper {

  String COLUMNS = "id, name, `index`, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `PreprocessConfig` WHERE name = #{name}")
  PreprocessConfigCollection selectByName(@Param("name") String name);

  @Insert("INSERT INTO `PreprocessConfig` (" + COLUMNS + ") VALUES (#{id}, #{name}, #{index}, "
      + "#{dataChangeCreateTime}, #{dataChangeUpdateTime}) ON DUPLICATE KEY UPDATE "
      + "`index` = VALUES(`index`), data_change_update_time = VALUES(data_change_update_time)")
  int upsertByName(PreprocessConfigCollection collection);
}
