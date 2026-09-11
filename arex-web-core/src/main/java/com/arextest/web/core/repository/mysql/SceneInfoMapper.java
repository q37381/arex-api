package com.arextest.web.core.repository.mysql;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `scene_info` table (whole-document JSON in {@code doc},
 * with the query / mutation keys promoted to columns). {@code querySceneInfo}'s
 * {@code OR(reCalculated, code NOT IN(-1,0))} filter and the code-guarded delete
 * mirror the mongo criteria exactly.
 */
@Mapper
public interface SceneInfoMapper {

  String COLUMNS = "id, plan_id, plan_item_id, category_key, code, re_calculated, doc, "
      + "data_change_create_time, data_change_update_time";

  @Select("SELECT " + COLUMNS + " FROM `scene_info` WHERE plan_id = #{planId} "
      + "AND plan_item_id = #{planItemId} AND category_key = #{categoryKey} LIMIT 1")
  SceneInfoEntity selectByPlanItemCategory(@Param("planId") String planId,
      @Param("planItemId") String planItemId, @Param("categoryKey") long categoryKey);

  @Select("SELECT " + COLUMNS + " FROM `scene_info` WHERE plan_id = #{planId} "
      + "AND plan_item_id = #{planItemId} AND (re_calculated = true OR code NOT IN (-1, 0))")
  List<SceneInfoEntity> selectByPlanIdPlanItemId(@Param("planId") String planId,
      @Param("planItemId") String planItemId);

  @Select("SELECT " + COLUMNS + " FROM `scene_info` WHERE id = #{id}")
  SceneInfoEntity selectById(@Param("id") String id);

  @Insert("INSERT INTO `scene_info` (" + COLUMNS + ") VALUES (#{e.id}, #{e.planId}, "
      + "#{e.planItemId}, #{e.categoryKey}, #{e.code}, #{e.reCalculated}, #{e.doc}, "
      + "#{e.dataChangeCreateTime}, #{e.dataChangeUpdateTime})")
  int insert(@Param("e") SceneInfoEntity e);

  @Update("UPDATE `scene_info` SET plan_id = #{e.planId}, plan_item_id = #{e.planItemId}, "
      + "category_key = #{e.categoryKey}, code = #{e.code}, re_calculated = #{e.reCalculated}, "
      + "doc = #{e.doc}, data_change_update_time = #{e.dataChangeUpdateTime} WHERE id = #{e.id}")
  int updateById(@Param("e") SceneInfoEntity e);

  @Delete("<script>DELETE FROM `scene_info` WHERE code != 0 AND plan_item_id IN "
      + "<foreach collection='planItemIds' item='pid' open='(' separator=',' close=')'>#{pid}"
      + "</foreach></script>")
  int deleteByPlanItemIds(@Param("planItemIds") Collection<String> planItemIds);

  @Delete("<script>DELETE FROM `scene_info` WHERE id IN "
      + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
      + "</script>")
  int deleteByIds(@Param("ids") Collection<String> ids);
}
