package com.portal.portal.constant;

public final class UserMessage {
    private UserMessage(){}
    public static final String VALIDATION_ERROR = "Validation error";
    public static final String USERNAME_IS_REQUIRED = "Username is required";
    public static final String USERNAME_MUST_BE_A_STRING = "Username must be a string";
    public static final String USERNAME_LENGTH_MUST_BE_FROM_1_TO_100 = "Username length must be from 1 to 100";
    public static final String USERNAME_OR_PASSWORD_IS_INCORRECT = "Username or password is incorrect";
    public static final String PASSWORD_IS_REQUIRED = "Password is required";
    public static final String PASSWORD_MUST_BE_A_STRING = "Password must be a string";
    public static final String PASSWORD_LENGTH_MUST_BE_FROM_6_TO_50 = "Password length must be from 6 to 50";
    public static final String PASSWORD_MUST_BE_STRONG =
            "Password must be 6-50 characters long and contain at least 1 lowercase letter, 1 uppercase letter, 1 number, and 1 symbol";
    public static final String CONFIRM_PASSWORD_IS_REQUIRED = "Confirm password is required";
    public static final String CONFIRM_PASSWORD_MUST_BE_A_STRING = "Confirm password must be a string";
    public static final String CONFIRM_PASSWORD_LENGTH_MUST_BE_FROM_6_TO_50 = "Confirm password length must be from 6 to 50";
    public static final String CONFIRM_PASSWORD_MUST_BE_STRONG =
            "Confirm password must be 6-50 characters long and contain at least 1 lowercase letter, 1 uppercase letter, 1 number, and 1 symbol";
    public static final String CONFIRM_PASSWORD_MUST_BE_THE_SAME_AS_PASSWORD = "Confirm password must be the same as password";

    public static final String LOGIN_SUCCESS = "Login success";
    public static final String REGISTER_SUCCESS = "Register success";
    public static final String ACCESS_TOKEN_IS_REQUIRED = "Access token is required";
    public static final String REFRESH_TOKEN_IS_REQUIRED = "Refresh token is required";
    public static final String REFRESH_TOKEN_IS_INVALID = "Refresh token is invalid";
    public static final String USED_REFRESH_TOKEN_OR_NOT_EXIST = "Used refresh token or not exist";
    public static final String LOGOUT_SUCCESS = "Logout success";
    public static final String USER_NOT_FOUND = "User not found";
    public static final String EMAIL_ALREADY_VERIFIED_BEFORE = "Email already verified before";

    public static final String REFRESH_TOKEN_SUCCESS = "Refresh token success";
}
