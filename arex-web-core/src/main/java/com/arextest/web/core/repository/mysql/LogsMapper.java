package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.params.QueryLogsParam;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper of the `logs` table (read-only in arex-api). The dynamic query
 * mirrors {@code LogsRepositoryImpl}: descending id cursor (equivalent to mongo's
 * {@code _id} sort for ObjectId-shaped ids), optional level / millis-range
 * filters, and per-tag equality against {@code contextMap.<key>} resolved through
 * {@code JSON_EXTRACT}. The single POJO parameter exposes its properties directly
 * to both the {@code <if>} tests and the {@code <foreach>} over {@code tags}.
 */
@Mapper
public interface LogsMapper {

  @Select("<script>SELECT id, level, millis, doc FROM `logs` "
      + "<where>"
      + "<if test='@org.apache.commons.lang3.StringUtils@isNotBlank(previousId)'>"
      + "AND id &lt; #{previousId}</if>"
      + "<if test='@org.apache.commons.lang3.StringUtils@isNotBlank(level)'>"
      + "AND level = #{level}</if>"
      + "<if test='startTime != null and endTime != null'>"
      + "AND millis &gt; #{startTime} AND millis &lt; #{endTime}</if>"
      + "<if test='tags != null and !tags.isEmpty()'>"
      + "<foreach collection='tags' index='k' item='v'>"
      + "AND JSON_UNQUOTE(JSON_EXTRACT(doc, CONCAT('$.contextMap.\"', #{k}, '\"'))) = #{v} "
      + "</foreach>"
      + "</if>"
      + "</where>"
      + "ORDER BY id DESC LIMIT #{pageSize}"
      + "</script>")
  List<LogsEntity> queryLogs(QueryLogsParam param);
}
