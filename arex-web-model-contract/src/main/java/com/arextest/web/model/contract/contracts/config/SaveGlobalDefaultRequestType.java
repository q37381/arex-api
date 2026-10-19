package com.arextest.web.model.contract.contracts.config;

import lombok.Data;

/**
 * Save request for the global configuration defaults.
 */
@Data
public class SaveGlobalDefaultRequestType {

  private GlobalDefaultConfigType globalDefault;
}
