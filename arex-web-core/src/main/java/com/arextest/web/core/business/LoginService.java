package com.arextest.web.core.business;

import com.arextest.common.jwt.JWTService;
import com.arextest.web.common.LoadResource;
import com.arextest.web.core.business.beans.MailService;
import com.arextest.web.core.repository.UserRepository;
import com.arextest.web.model.contract.contracts.login.LoginAsGuestResponseType;
import com.arextest.web.model.contract.contracts.login.ModifyUserFavoriteAppRequestType;
import com.arextest.web.model.contract.contracts.login.QueryUserFavoriteAppResponseType;
import com.arextest.web.model.contract.contracts.login.UpdateUserProfileRequestType;
import com.arextest.web.model.contract.contracts.login.UserProfileResponseType;
import com.arextest.web.model.contract.contracts.login.VerifyRequestType;
import com.arextest.web.model.contract.contracts.login.VerifyResponseType;
import com.arextest.web.model.dto.UserDto;
import com.arextest.web.model.enums.SendEmailType;
import com.arextest.web.model.enums.UserStatusType;
import com.arextest.web.model.mapper.UserMapper;
import java.security.SecureRandom;
import java.util.List;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoginService {

  private static final String SEND_VERIFICATION_CODE_SUBJECT = "[ArexTest] Verification code";
  private static final String VERIFICATION_CODE_PLACEHOLDER = "{{verificationCode}}";
  private static final String VERIFICATION_CODE_EMAIL_TEMPLATE = "classpath:verificationCodeEmailTemplate.htm";
  private static final String GUEST_PREFIX = "GUEST_";
  private static final SecureRandom random = new SecureRandom();

  /**
   * Offline login switch. When enabled the external mail service is bypassed:
   * getVerificationCode succeeds without sending an email, and verify() accepts
   * the fixed code below for any account (created on demand as VERIFIED). Intended
   * for offline / standalone deployments only - keep it disabled in production.
   */
  @Value("${arex.api.offline-login.enabled:false}")
  private boolean offlineLoginEnabled;

  @Value("${arex.api.offline-login.code:888888}")
  private String offlineLoginCode;

  /**
   * Db-code login switch (temporary / manual account management). When enabled,
   * accounts are inserted by hand into the {@code user} table with a static
   * {@code verification_code}, and login compares the submitted code directly
   * against that stored column - no email is sent and the code is never rotated.
   * Takes precedence over the offline-login master code. Keep disabled in production.
   */
  @Value("${arex.api.db-code-login.enabled:false}")
  private boolean dbCodeLoginEnabled;

  @Resource
  private UserRepository userRepository;

  @Resource
  private LoadResource loadResource;

  @Resource
  private MailService mailService;

  @Resource
  private JWTService jwtService;

  public Boolean sendVerifyCodeByEmail(String emailTo) {
    // Db-code login: the code is managed manually in the user table, so never send
    // mail and never overwrite the stored verification_code. Login happens in verify().
    if (dbCodeLoginEnabled) {
      LOGGER.info("Db-code login enabled, skipping verification-code email for [{}]", emailTo);
      return true;
    }
    // Offline login: the external mail service is unreachable, so skip sending and
    // let the fixed offline code (arex.api.offline-login.code) authenticate the
    // user in verify(). The account is created on demand so it can log in directly.
    if (offlineLoginEnabled) {
      ensureOfflineUser(emailTo);
      LOGGER.info("Offline login enabled, verification code for [{}] is [{}]", emailTo,
          offlineLoginCode);
      return true;
    }
    String template = loadResource.getResource(VERIFICATION_CODE_EMAIL_TEMPLATE);
    UserDto user = new UserDto();
    user.setUserName(emailTo);
    user.setVerificationCode(generateVerificationCode());
    user.setVerificationTime(System.currentTimeMillis());
    boolean success = userRepository.saveUser(user);
    if (success) {
      template = template.replace(VERIFICATION_CODE_PLACEHOLDER, user.getVerificationCode());
      success =
          mailService.sendEmail(user.getUserName(), SEND_VERIFICATION_CODE_SUBJECT, template,
              SendEmailType.LOGIN);
    }
    return success;
  }

  public VerifyResponseType verify(VerifyRequestType request) {
    VerifyResponseType responseType = new VerifyResponseType();

    boolean exist;
    if (dbCodeLoginEnabled) {
      // Db-code login: query the manually-managed account and compare the submitted
      // code against the stored verification_code column - no 5-minute window, no
      // code rotation.
      UserDto stored = userRepository.queryUserProfile(request.getUserName());
      exist = stored != null && StringUtils.isNotBlank(stored.getVerificationCode())
          && stored.getVerificationCode().equals(request.getVerificationCode());
    } else if (offlineLoginEnabled && offlineLoginCode.equals(request.getVerificationCode())) {
      // Offline master code: accept without the emailed code / 5-minute window,
      // creating the account on demand so post-login queries work normally.
      ensureOfflineUser(request.getUserName());
      exist = true;
    } else {
      exist = userRepository.verify(request.getUserName(), request.getVerificationCode());
      if (exist) {
        UserDto userDto = new UserDto();
        userDto.setUserName(request.getUserName());
        userDto.setVerificationCode(generateVerificationCode());
        exist = userRepository.saveUser(userDto);
      }
    }
    if (exist) {
      responseType.setSuccess(true);
      responseType.setUserName(request.getUserName());
      responseType.setAccessToken(jwtService.makeAccessToken(request.getUserName()));
      responseType.setRefreshToken(jwtService.makeRefreshToken(request.getUserName()));
    } else {
      responseType.setSuccess(false);
    }
    return responseType;
  }

  public UserProfileResponseType queryUserProfile(String userName) {
    return UserMapper.INSTANCE.contractFromDto(userRepository.queryUserProfile(userName));
  }

  public Boolean updateUserProfile(UpdateUserProfileRequestType request) {
    UserDto dto = UserMapper.INSTANCE.dtoFromContract(request);
    return userRepository.updateUserProfile(dto);
  }

  public VerifyResponseType refresh(String userName) {
    VerifyResponseType responseType = new VerifyResponseType();
    responseType.setSuccess(true);
    responseType.setUserName(userName);
    responseType.setAccessToken(jwtService.makeAccessToken(userName));
    responseType.setRefreshToken(jwtService.makeRefreshToken(userName));
    return responseType;
  }

  public LoginAsGuestResponseType loginAsGuest(String userName) {
    LoginAsGuestResponseType response = new LoginAsGuestResponseType();
    if (StringUtils.isEmpty(userName)) {
      // retry 3 times
      for (int i = 0; i < 3; i++) {
        String guestName = generateGuestUserName();
        if (!userRepository.existUserName(guestName)) {
          userName = guestName;
          break;
        }
      }
    }
    if (StringUtils.isEmpty(userName)) {
      response.setSuccess(false);
      return response;
    }
    UserDto user = new UserDto();
    user.setUserName(userName);
    user.setStatus(UserStatusType.GUEST);
    Boolean result = userRepository.saveUser(user);
    if (Boolean.TRUE.equals(result)) {
      response.setUserName(userName);
      response.setSuccess(true);
      response.setAccessToken(jwtService.makeAccessToken(userName));
      response.setRefreshToken(jwtService.makeRefreshToken(userName));
    } else {
      response.setSuccess(false);
    }

    return response;
  }

  public QueryUserFavoriteAppResponseType queryUserFavoriteApp(String userName) {
    return UserMapper.INSTANCE.queryUserFavoriteAppFromDto(
        userRepository.queryUserProfile(userName));
  }

  public Boolean insertUserFavoriteApp(ModifyUserFavoriteAppRequestType request) {
    return userRepository.insertUserFavoriteApp(request.getUserName(), request.getFavoriteApp());
  }

  public Boolean removeUserFavoriteApp(ModifyUserFavoriteAppRequestType request) {
    return userRepository.removeUserFavoriteApp(request.getUserName(), request.getFavoriteApp());
  }

  public List<UserDto> queryVerifiedUseWithKeyword(String keyword) {
    return userRepository.queryVerifiedUseWithKeyword(keyword);
  }

  /**
   * Create the offline account on demand as VERIFIED. No-op when the user name is
   * blank or already exists, so an existing profile / favorite apps are never
   * overwritten by the upsert.
   */
  private void ensureOfflineUser(String userName) {
    if (StringUtils.isBlank(userName)
        || Boolean.TRUE.equals(userRepository.existUserName(userName))) {
      return;
    }
    UserDto user = new UserDto();
    user.setUserName(userName);
    user.setStatus(UserStatusType.VERIFIED);
    userRepository.saveUser(user);
  }

  private String generateVerificationCode() {
    StringBuilder verificationCode = new StringBuilder(6);
    for (int i = 0; i < 6; i++) {
      verificationCode.append(random.nextInt(10));
    }
    return verificationCode.toString();
  }

  private String generateGuestUserName() {
    StringBuilder guestName = new StringBuilder(20);
    guestName.append(GUEST_PREFIX);
    for (int i = 0; i < 15; i++) {
      guestName
          .append(UserStatusType.VALID_USERNAME_CHAR[random.nextInt(
              UserStatusType.VALID_USERNAME_CHAR.length)]);
    }
    return guestName.toString();
  }

}
