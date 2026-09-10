package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Single MyBatis mapper serving the seven {@code ConfigComparison*} tables.
 * They share an identical column layout (all mongo collections extend
 * {@code AbstractComparisonDetails}), so the table name is passed per call via
 * {@code ${table}} - an internal constant supplied by each repository, never
 * user input. {@code <=>} is the MySQL null-safe equality used to mirror mongo's
 * {@code Criteria.is(null)}.
 */
@Mapper
public interface ComparisonConfigMapper {

  String COLUMNS =
      "id, app_id, operation_id, compare_config_type, fs_interface_id, dependency_id, "
          + "detail_key, doc, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE app_id = #{appId}")
  List<ComparisonConfigEntity> listByAppId(@Param("table") String table,
      @Param("appId") String appId);

  @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE app_id = #{appId} "
      + "AND operation_id = #{operationId} AND compare_config_type = #{compareConfigType}")
  List<ComparisonConfigEntity> listByAppIdOperationId(@Param("table") String table,
      @Param("appId") String appId, @Param("operationId") String operationId,
      @Param("compareConfigType") int compareConfigType);

  @Select("<script>SELECT " + COLUMNS + " FROM `${table}` WHERE fs_interface_id &lt;=&gt; "
      + "#{interfaceId} "
      + "<if test='@org.apache.commons.lang3.StringUtils@isNotBlank(operationId)'>"
      + "OR (operation_id = #{operationId} AND dependency_id IS NULL)</if></script>")
  List<ComparisonConfigEntity> queryByInterfaceIdAndOperationId(@Param("table") String table,
      @Param("interfaceId") String interfaceId, @Param("operationId") String operationId);

  @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE id = #{id}")
  ComparisonConfigEntity selectById(@Param("table") String table, @Param("id") String id);

  @Select("SELECT " + COLUMNS + " FROM `${table}` WHERE app_id <=> #{appId} "
      + "AND operation_id <=> #{operationId} AND compare_config_type = #{compareConfigType} "
      + "AND fs_interface_id <=> #{fsInterfaceId} AND dependency_id <=> #{dependencyId} "
      + "AND detail_key <=> #{detailKey} LIMIT 1")
  ComparisonConfigEntity selectByCompositeKey(@Param("table") String table,
      @Param("appId") String appId, @Param("operationId") String operationId,
      @Param("compareConfigType") int compareConfigType,
      @Param("fsInterfaceId") String fsInterfaceId, @Param("dependencyId") String dependencyId,
      @Param("detailKey") String detailKey);

  @Insert("INSERT INTO `${table}` (" + COLUMNS + ") VALUES (#{e.id}, #{e.appId}, #{e.operationId}, "
      + "#{e.compareConfigType}, #{e.fsInterfaceId}, #{e.dependencyId}, #{e.detailKey}, #{e.doc}, "
      + "#{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("table") String table, @Param("e") ComparisonConfigEntity e);

  @Update("UPDATE `${table}` SET app_id = #{e.appId}, operation_id = #{e.operationId}, "
      + "compare_config_type = #{e.compareConfigType}, fs_interface_id = #{e.fsInterfaceId}, "
      + "dependency_id = #{e.dependencyId}, detail_key = #{e.detailKey}, doc = #{e.doc}, "
      + "data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("table") String table, @Param("e") ComparisonConfigEntity e);

  @Delete("DELETE FROM `${table}` WHERE id = #{id}")
  int deleteById(@Param("table") String table, @Param("id") String id);

  @Delete("DELETE FROM `${table}` WHERE app_id = #{appId}")
  int deleteByAppId(@Param("table") String table, @Param("appId") String appId);

  @Select("<script>SELECT " + COLUMNS + " FROM `${table}` WHERE app_id = #{appId} "
      + "AND compare_config_type = #{compareConfigType} AND (operation_id IS NULL "
      + "<if test='operationId != null'>"
      + "OR (operation_id = #{operationId} AND dependency_id IS NULL)</if>"
      + "<if test='operationId == null and dependencyIds != null and !dependencyIds.isEmpty()'>"
      + "OR dependency_id IN <foreach collection='dependencyIds' item='dep' open='(' separator=',' "
      + "close=')'>#{dep}</foreach></if>)</script>")
  List<ComparisonConfigEntity> queryConfigOfCategory(@Param("table") String table,
      @Param("appId") String appId, @Param("compareConfigType") int compareConfigType,
      @Param("operationId") String operationId,
      @Param("dependencyIds") List<String> dependencyIds);
}
