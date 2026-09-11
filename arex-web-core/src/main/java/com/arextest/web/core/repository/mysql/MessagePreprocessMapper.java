package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dao.mongodb.MessagePreprocessCollection;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `message_preprocess` table (flat: key + path +
 * publishDate). {@code (key, path)} is the unique upsert key; {@code key} is a
 * MySQL reserved word (backticked). publishDate is only written on insert,
 * mirroring mongo's setOnInsert.
 */
@Mapper
public interface MessagePreprocessMapper {

  String COLUMNS =
      "id, `key`, path, publish_date, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `message_preprocess` WHERE `key` = #{key}")
  List<MessagePreprocessCollection> selectByKey(@Param("key") String key);

  @Select("SELECT " + COLUMNS + " FROM `message_preprocess` WHERE `key` = #{key} AND path = #{path}")
  MessagePreprocessCollection selectByKeyPath(@Param("key") String key, @Param("path") String path);

  @Insert("INSERT INTO `message_preprocess` (" + COLUMNS + ") VALUES (#{id}, #{key}, #{path}, "
      + "#{publishDate}, #{dataChangeCreateTime}, #{dataChangeUpdateTime}) ON DUPLICATE KEY UPDATE "
      + "data_change_update_time = VALUES(data_change_update_time)")
  int upsertByKeyPath(MessagePreprocessCollection collection);
}
