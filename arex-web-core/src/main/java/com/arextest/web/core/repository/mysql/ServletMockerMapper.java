package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dao.mongodb.ServletMockerCollection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `servlet_mocker` table. Read-only in arex-api (rows are
 * written externally), so only the two cursor queries the mongo impl performs
 * are mapped; {@code index} is the pagination cursor column (a MySQL reserved
 * word, hence backticked) and ordering is by id, mirroring mongo's _id sort.
 */
@Mapper
public interface ServletMockerMapper {

  String COLUMNS =
      "id, app_id, path, request, response, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `servlet_mocker` ORDER BY id DESC LIMIT #{step}")
  List<ServletMockerCollection> selectRecent(@Param("step") Integer step);

  @Select("SELECT " + COLUMNS + " FROM `servlet_mocker` WHERE `index` > #{index} "
      + "ORDER BY id ASC LIMIT #{step}")
  List<ServletMockerCollection> selectAfterIndex(@Param("index") String index,
      @Param("step") Integer step);
}
