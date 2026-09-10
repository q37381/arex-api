package com.arextest.web.core.repository.mysql;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.util.Date;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * Shared JSON (de)serialization and time conversion helpers for the mysql
 * backend of arex-api. Mirrors the ConfigJsonSupport used by arex-storage /
 * arex-schedule: complex mongo sub documents (maps, sets, nested objects,
 * arrays) are persisted as JSON text columns and converted here, and the
 * epoch-millis to Date / Timestamp conversions used by the DTOs are
 * centralized.
 */
@Slf4j
public final class MysqlJsonSupport {

  private static final ObjectMapper MAPPER = new ObjectMapper()
      .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  private MysqlJsonSupport() {
  }

  public static String writeJson(Object value) {
    if (value == null) {
      return null;
    }
    try {
      return MAPPER.writeValueAsString(value);
    } catch (Exception e) {
      LOGGER.warn("serialize field failed: {}", e.getMessage());
      return null;
    }
  }

  public static <T> T readJson(String json, Class<T> type) {
    if (StringUtils.isEmpty(json)) {
      return null;
    }
    try {
      return MAPPER.readValue(json, type);
    } catch (Exception e) {
      LOGGER.warn("deserialize field failed: {}", e.getMessage());
      return null;
    }
  }

  public static <T> T readJson(String json, TypeReference<T> type) {
    if (StringUtils.isEmpty(json)) {
      return null;
    }
    try {
      return MAPPER.readValue(json, type);
    } catch (Exception e) {
      LOGGER.warn("deserialize field failed: {}", e.getMessage());
      return null;
    }
  }

  public static Long toMillis(Date date) {
    return date == null ? null : date.getTime();
  }

  public static Date toDate(Long millis) {
    return millis == null ? null : new Date(millis);
  }

  public static Timestamp toTimestamp(Long millis) {
    return millis == null ? null : new Timestamp(millis);
  }

  public static Long toMillis(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.getTime();
  }

  /**
   * Mongo ObjectId-like unique id for rows whose mongo edition relied on the
   * auto-generated {@code _id}.
   */
  public static String newId() {
    return java.util.UUID.randomUUID().toString().replace("-", "");
  }

  /**
   * Merge the non-null top-level fields of {@code overlay} onto the JSON object
   * {@code baseJson}, mirroring mongo's {@code appendFullProperties} (which only
   * $set non-null fields). Used by the whole-document mysql repositories so that
   * a partial incoming object does not erase already-stored fields. When
   * {@code baseJson} is empty the overlay is serialized as-is.
   */
  public static String mergeNonNullDoc(String baseJson, Object overlay) {
    try {
      com.fasterxml.jackson.databind.node.ObjectNode base = StringUtils.isEmpty(baseJson)
          ? MAPPER.createObjectNode()
          : (com.fasterxml.jackson.databind.node.ObjectNode) MAPPER.readTree(baseJson);
      com.fasterxml.jackson.databind.JsonNode overNode = MAPPER.valueToTree(overlay);
      if (overNode.isObject()) {
        java.util.Iterator<java.util.Map.Entry<String, com.fasterxml.jackson.databind.JsonNode>>
            fields = overNode.fields();
        while (fields.hasNext()) {
          java.util.Map.Entry<String, com.fasterxml.jackson.databind.JsonNode> field =
              fields.next();
          if (field.getValue() != null && !field.getValue().isNull()) {
            base.set(field.getKey(), field.getValue());
          }
        }
      }
      return MAPPER.writeValueAsString(base);
    } catch (Exception e) {
      LOGGER.warn("merge document failed: {}", e.getMessage());
      return writeJson(overlay);
    }
  }
}
