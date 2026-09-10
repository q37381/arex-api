package com.arextest.web.core.repository.mysql;

import lombok.Data;

/**
 * Whole-document row of the `logs` table. arex-api only reads this table (rows
 * are written by the log appender), so {@code level} and {@code millis} are
 * promoted to columns purely as query filters and the full {@code LogsCollection}
 * (including its nested contextMap / source / thrown) is kept as JSON in
 * {@code doc}.
 */
@Data
public class LogsEntity {

  private String id;
  private String level;
  private Long millis;
  private String doc;
}
