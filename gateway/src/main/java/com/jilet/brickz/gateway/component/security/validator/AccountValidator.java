package com.jilet.brickz.gateway.component.security.validator;

import com.jilet.brickz.gateway.exception.code.AccountAccessibilityErrorCode;
import com.jilet.brickz.gateway.exception.code.AccountCreationErrorCode;
import com.jilet.brickz.exception.core.BrickzRuntimeException;
import com.jilet.brickz.gateway.dto.security.AccountCreateDTO;
import com.jilet.brickz.gateway.dto.security.LoginRequestDTO;
import com.jilet.brickz.gateway.repository.security.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
@RefreshScope
public class AccountValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");
    private static final Pattern MAIL_ADDRESS_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^\\S+$");
    private static final Pattern NICKNAME_PATTERN = Pattern.compile("^[\\p{L}\\p{N} ._-]+$");
    private static final Pattern PHONE_NUMBER_PATTERN = Pattern.compile("^\\+?[0-9\\s()-]{7,}$");

    @Value("${brickz.account.username.min-length}")
    private Integer usernameMinLength;

    @Value("${brickz.account.username.max-length}")
    private Integer usernameMaxLength;

    @Value("${brickz.account.password.min-length}")
    private Integer passwordMinLength;

    @Value("${brickz.account.password.max-length}")
    private Integer passwordMaxLength;

    @Value("${brickz.account.nickname.min-length}")
    private Integer nicknameMinLength;

    @Value("${brickz.account.nickname.max-length}")
    private Integer nicknameMaxLength;

    @Value("${brickz.account.phone-number.max-length}")
    private Integer phoneNumberMaxLength;

    private final CompromisedPasswordChecker compromisedPasswordChecker;
    private final AccountRepository accountRepository;

    public void validateAccountCreateRequest(AccountCreateDTO dto){
        validateUsernameForCreation(dto.username());
        validateMailAddressForCreation(dto.mailAddress());
        validatePasswordForCreation(dto.password());
        validateNicknameForCreation(dto.nickname());
        validatePhoneNumberForCreation(dto.phoneNumber());
    }

    public void validateLoginRequest(LoginRequestDTO dto){
        validateUsernameForLogin(dto.username());
        validatePasswordForLogin(dto.password());
    }

    private void validateUsernameForLogin(String usernameOrMailAddress){
        if(usernameOrMailAddress == null || usernameOrMailAddress.isBlank()){
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Username is empty");
        }
    }

    private void validatePasswordForLogin(String password){
        if(password == null || password.isBlank()){
            throw new BrickzRuntimeException(AccountAccessibilityErrorCode.BAD_CREDENTIALS, "Password is empty");
        }
    }

    private void validateUsernameForCreation(String username){

        if(username == null || username.isBlank()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Username can not be null or empty");
        }

        if(username.length() < usernameMinLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Username must be at least " + usernameMinLength + " characters long.");
        }

        if(username.length() > usernameMaxLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Username must be at most " + usernameMaxLength + " characters long.");
        }

        if(!USERNAME_PATTERN.matcher(username).matches()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Username can only contain ASCII letters, digits, dots, underscores and hyphens.");
        }

        var account = accountRepository.findByUsernameAndDeletedFalse(username);
        if(account.isPresent()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Registration field is unavailable.");
        }
    }

    private void validateMailAddressForCreation(String mailAddress){
        if(mailAddress == null || mailAddress.isBlank()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Mail address can not be null or empty");
        }

        if(!MAIL_ADDRESS_PATTERN.matcher(mailAddress).matches()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Mail address is not valid.");
        }

        var account = accountRepository.findByMailAddressAndDeletedFalse(mailAddress);
        if(account.isPresent()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Registration field is unavailable.");
        }
    }

    private void validatePasswordForCreation(String password){
        if(password == null || password.isBlank()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PASSWORD_UNACCEPTABLE, "Password can not be null or empty");
        }

        if(password.length() < passwordMinLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PASSWORD_UNACCEPTABLE, "Password must be at least " + passwordMinLength + " characters long.");
        }

        if (password.length() > passwordMaxLength) {
            throw new BrickzRuntimeException(AccountCreationErrorCode.PASSWORD_UNACCEPTABLE, "Password must be at most " + passwordMaxLength + " characters long.");
        }

        if(!PASSWORD_PATTERN.matcher(password).matches()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PASSWORD_UNACCEPTABLE, "Password must not contain whitespace characters.");
        }

        if(compromisedPasswordChecker.check(password).isCompromised()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PASSWORD_UNACCEPTABLE, "Password is too common. Please choose a different password.");
        }
    }

    private void validateNicknameForCreation(String nickname){
        if(nickname == null || nickname.isBlank()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.NICKNAME_UNACCEPTABLE, "Nickname can not be null or empty.");
        }

        if(nickname.length() < nicknameMinLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.NICKNAME_UNACCEPTABLE, "Nickname must be at least " + nicknameMinLength + " characters long.");
        }

        if(nickname.length() > nicknameMaxLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.NICKNAME_UNACCEPTABLE, "Nickname must be at most " + nicknameMaxLength + " characters long.");
        }

        if(!NICKNAME_PATTERN.matcher(nickname).matches()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.NICKNAME_UNACCEPTABLE, "Nickname can only contain letters, digits, spaces, dots, underscores and hyphens.");
        }
    }

    private void validatePhoneNumberForCreation(String phoneNumber){
        if(phoneNumber == null || phoneNumber.isBlank()){
            return; // phone number is optional
        }

        if(phoneNumber.length() > phoneNumberMaxLength){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PHONE_NUMBER_UNACCEPTABLE, "Phone number must be at most " + phoneNumberMaxLength + " characters long.");
        }

        if(!PHONE_NUMBER_PATTERN.matcher(phoneNumber).matches()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.PHONE_NUMBER_UNACCEPTABLE, "Phone number is not valid. It must contain only digits, spaces, parentheses, hyphens, and an optional leading '+'.");
        }

        var account = accountRepository.findByPhoneNumberAndDeletedFalse(phoneNumber);
        if(account.isPresent()){
            throw new BrickzRuntimeException(AccountCreationErrorCode.REGISTRATION_FIELD_UNAVAILABLE, "Registration field is unavailable.");
        }
    }

}
