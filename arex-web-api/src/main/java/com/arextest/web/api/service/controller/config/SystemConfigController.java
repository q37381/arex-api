package com.arextest.web.api.service.controller.config;

import com.arextest.common.model.response.Response;
import com.arextest.common.model.response.ResponseCode;
import com.arextest.common.utils.ResponseUtils;
import com.arextest.common.utils.ResponseUtils_New;
import com.arextest.web.api.service.controller.Constants;
import com.arextest.web.common.LogUtils;
import com.arextest.web.common.exception.ArexApiResponseCode;
import com.arextest.web.core.business.SystemAdminPermission;
import com.arextest.web.core.business.SystemConfigurationService;
import com.arextest.web.model.contract.contracts.config.GlobalDefaultConfigType;
import com.arextest.web.model.contract.contracts.config.SaveGlobalDefaultRequestType;
import com.arextest.web.model.contract.contracts.config.SaveSystemConfigRequestType;
import com.arextest.web.model.contract.contracts.config.SystemConfigWithProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author wildeslam.
 * @create 2023/9/26 11:25
 */
@Controller
@RequestMapping("/api/system/config")
@Slf4j
public class SystemConfigController {

  @Resource
  private SystemConfigurationService systemConfigurationService;

  @Resource
  private SystemAdminPermission systemAdminPermission;


  @PostMapping("/save")
  @ResponseBody
  public Response saveSystemConfig(@RequestBody SaveSystemConfigRequestType request,
      @RequestHeader(name = Constants.ACCESS_TOKEN, required = false) String token) {
    if (request.getSystemConfig() == null) {
      return ResponseUtils.errorResponse("System config is null",
          ResponseCode.REQUESTED_PARAMETER_INVALID);
    }
    if (!systemAdminPermission.isAdministratorByToken(token)) {
      return noPermission();
    }
    return ResponseUtils.successResponse(
        systemConfigurationService.saveConfig(request.getSystemConfig()));
  }

  @GetMapping("/list")
  @ResponseBody
  public Response listSystemConfig() {
    SystemConfigWithProperties systemConfigWithProperties = systemConfigurationService.listSystemConfig();
    LogUtils.info(LOGGER, "listSystemConfig:{}", systemConfigWithProperties);
    return ResponseUtils.successResponse(
        systemConfigWithProperties
    );
  }

  @GetMapping("/query/{key}")
  @ResponseBody
  public Response querySystemConfigByKey(@PathVariable String key) {
    return ResponseUtils.successResponse(
        systemConfigurationService.getSystemConfigByKey(key)
    );
  }

  @GetMapping("/delete/{key}")
  @ResponseBody
  public Response deleteSystemConfigByKey(@PathVariable String key,
      @RequestHeader(name = Constants.ACCESS_TOKEN, required = false) String token) {
    if (!systemAdminPermission.isAdministratorByToken(token)) {
      return noPermission();
    }
    return ResponseUtils.successResponse(systemConfigurationService.deleteSystemConfigByKey(key));
  }

  @GetMapping("/global")
  @ResponseBody
  public Response getGlobalDefaults() {
    GlobalDefaultConfigType globalDefaults = systemConfigurationService.getGlobalDefaults();
    return ResponseUtils.successResponse(globalDefaults);
  }

  @PostMapping("/global/save")
  @ResponseBody
  public Response saveGlobalDefaults(@RequestBody SaveGlobalDefaultRequestType request,
      @RequestHeader(name = Constants.ACCESS_TOKEN, required = false) String token) {
    if (request.getGlobalDefault() == null) {
      return ResponseUtils.errorResponse("Global default is null",
          ResponseCode.REQUESTED_PARAMETER_INVALID);
    }
    if (!systemAdminPermission.isAdministratorByToken(token)) {
      return noPermission();
    }
    return ResponseUtils.successResponse(
        systemConfigurationService.saveGlobalDefaults(request.getGlobalDefault()));
  }

  /**
   * Whether the caller is allowed to write the globally effective configuration; the settings UI
   * renders those blocks read-only when this answers false.
   */
  @GetMapping("/admin/self")
  @ResponseBody
  public Response isAdministrator(
      @RequestHeader(name = Constants.ACCESS_TOKEN, required = false) String token) {
    return ResponseUtils.successResponse(systemAdminPermission.isAdministratorByToken(token));
  }

  private Response noPermission() {
    return ResponseUtils_New.errorResponse(Constants.NO_PERMISSION,
        ArexApiResponseCode.APP_AUTH_NO_PERMISSION);
  }

}