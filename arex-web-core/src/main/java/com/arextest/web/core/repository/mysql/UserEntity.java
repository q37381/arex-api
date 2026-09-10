package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Flat relational row of the `User` table (mongo User collection). Column names
 * map to these fields via mybatis map-underscore-to-camel-case. favoriteApps is
 * persisted as a JSON text column.
 */
@Data
public class UserEntity {

  private String id;
  private String userName;
  private String verificationCode;
  private Long verificationTime;
  private String profile;
  private String favoriteApps;
  private Integer status;
  private Long dataChangeCreateTime;
  private Long dataChangeUpdateTime;
}
