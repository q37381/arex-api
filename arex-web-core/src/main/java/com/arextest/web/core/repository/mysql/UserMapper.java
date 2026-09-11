package com.arextest.web.core.repository.mysql;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis mapper of the `user` table (mongo User collection). The table name is
 * quoted because USER is a reserved word in mysql.
 */
@Mapper
public interface UserMapper {

  String COLUMNS = "id, user_name, verification_code, verification_time, profile, favorite_apps, "
      + "status, data_change_create_time, data_change_update_time";

  @Insert("<script>INSERT INTO `user` (" + COLUMNS + ") VALUES "
      + "(#{id}, #{userName}, #{verificationCode}, #{verificationTime}, #{profile}, "
      + "#{favoriteApps}, #{status}, #{dataChangeCreateTime}, #{dataChangeUpdateTime}) "
      + "ON DUPLICATE KEY UPDATE "
      + "verification_code = VALUES(verification_code), "
      + "verification_time = VALUES(verification_time), "
      + "profile = VALUES(profile), "
      + "favorite_apps = VALUES(favorite_apps), "
      + "status = VALUES(status), "
      + "data_change_update_time = VALUES(data_change_update_time)</script>")
  int upsert(UserEntity entity);

  @Select("SELECT " + COLUMNS + " FROM `user` WHERE user_name = #{userName}")
  UserEntity selectByUserName(@Param("userName") String userName);

  @Select("<script>SELECT COUNT(*) FROM `user` WHERE user_name = #{userName} "
      + "AND verification_code = #{verificationCode} "
      + "AND verification_time &gt; #{minTime}</script>")
  long countVerify(@Param("userName") String userName,
      @Param("verificationCode") String verificationCode, @Param("minTime") Long minTime);

  @Select("<script>SELECT " + COLUMNS + " FROM `user` "
      + "WHERE (status IS NULL OR status != #{guestStatus}) "
      + "<if test='keyword != null'>AND user_name LIKE CONCAT('%', #{keyword}, '%')</if> "
      + "LIMIT #{limit}</script>")
  List<UserEntity> queryVerifiedWithKeyword(@Param("guestStatus") Integer guestStatus,
      @Param("keyword") String keyword, @Param("limit") int limit);

  @Update("UPDATE `user` SET favorite_apps = #{favoriteApps}, "
      + "data_change_update_time = #{now} WHERE user_name = #{userName}")
  int updateFavoriteApps(@Param("userName") String userName,
      @Param("favoriteApps") String favoriteApps, @Param("now") Long now);
}
