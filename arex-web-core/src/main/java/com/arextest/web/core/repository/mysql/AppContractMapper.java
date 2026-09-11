package com.arextest.web.core.repository.mysql;

import com.arextest.web.model.dao.mongodb.AppContractCollection;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `app_contract` table. The mongo collection is flat (all
 * scalar columns, {@code contract} holds the serialized contract text), so the
 * collection itself is the row type. {@code contract} is backticked defensively.
 * The {@code updateById} statement only sets non-null columns, mirroring mongo's
 * {@code appendFullProperties}; the create time is never rewritten on update.
 */
@Mapper
public interface AppContractMapper {

  String COLUMNS = "id, app_id, contract_type, operation_id, operation_name, operation_type, "
      + "`contract`, data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE id = #{id}")
  AppContractCollection selectById(@Param("id") String id);

  @Select("<script>SELECT " + COLUMNS + " FROM `app_contract` WHERE operation_id IN "
      + "<foreach collection='opIds' item='op' open='(' separator=',' close=')'>#{op}</foreach>"
      + "</script>")
  List<AppContractCollection> selectByOperationIds(@Param("opIds") List<String> opIds);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE id = #{id} "
      + "AND contract_type = #{contractType} LIMIT 1")
  AppContractCollection selectByIdAndType(@Param("id") String id,
      @Param("contractType") Integer contractType);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE operation_id = #{operationId} "
      + "AND contract_type = #{contractType} LIMIT 1")
  AppContractCollection selectByOperationIdAndType(@Param("operationId") String operationId,
      @Param("contractType") Integer contractType);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE app_id = #{appId} "
      + "AND contract_type = #{contractType} LIMIT 1")
  AppContractCollection selectByAppIdAndType(@Param("appId") String appId,
      @Param("contractType") Integer contractType);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE operation_id = #{operationId} "
      + "AND operation_type = #{operationType} AND operation_name = #{operationName} LIMIT 1")
  AppContractCollection selectByDependency(@Param("operationId") String operationId,
      @Param("operationType") String operationType, @Param("operationName") String operationName);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE operation_id = #{operationId} "
      + "AND operation_type = #{operationType} AND operation_name = #{operationName} "
      + "AND contract_type = #{contractType} LIMIT 1")
  AppContractCollection selectByDependencyAndType(@Param("operationId") String operationId,
      @Param("operationType") String operationType, @Param("operationName") String operationName,
      @Param("contractType") Integer contractType);

  @Select("<script>SELECT " + COLUMNS + " FROM `app_contract` "
      + "<where>"
      + "<if test='@org.apache.commons.lang3.StringUtils@isNotBlank(appId)'>"
      + "AND app_id = #{appId}</if>"
      + "<if test='@org.apache.commons.lang3.StringUtils@isNotBlank(operationId)'>"
      + "AND operation_id = #{operationId}</if>"
      + "</where></script>")
  List<AppContractCollection> selectByAppIdOperationId(@Param("appId") String appId,
      @Param("operationId") String operationId);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE app_id = #{appId}")
  List<AppContractCollection> selectByAppId(@Param("appId") String appId);

  @Select("SELECT " + COLUMNS + " FROM `app_contract` WHERE app_id = #{appId} "
      + "AND operation_name = #{operationName} AND operation_type = #{operationType}")
  List<AppContractCollection> selectDependencyWithAppId(@Param("appId") String appId,
      @Param("operationName") String operationName, @Param("operationType") String operationType);

  @Insert("INSERT INTO `app_contract` (" + COLUMNS + ") VALUES (#{id}, #{appId}, #{contractType}, "
      + "#{operationId}, #{operationName}, #{operationType}, #{contract}, "
      + "#{dataChangeCreateTime}, #{dataChangeUpdateTime})")
  int insert(AppContractCollection collection);

  @Update("<script>UPDATE `app_contract` <set>"
      + "<if test='appId != null'>app_id = #{appId},</if>"
      + "<if test='contractType != null'>contract_type = #{contractType},</if>"
      + "<if test='operationId != null'>operation_id = #{operationId},</if>"
      + "<if test='operationName != null'>operation_name = #{operationName},</if>"
      + "<if test='operationType != null'>operation_type = #{operationType},</if>"
      + "<if test='contract != null'>`contract` = #{contract},</if>"
      + "data_change_update_time = #{dataChangeUpdateTime}"
      + "</set> WHERE id = #{id}</script>")
  int updateById(AppContractCollection collection);
}
