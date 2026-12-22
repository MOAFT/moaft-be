package com.moaft.domain.user.dto;

import java.util.regex.Pattern;

// 아이디: 소문자·숫자·밑줄 4~10자 (AUTH-02)
public final class UsernameRule {

    public static final String REGEX = "^[a-z0-9_]{4,10}$";
    private static final Pattern PATTERN = Pattern.compile(REGEX);

    private UsernameRule() {
    }

    public static boolean isValid(String username) {
        return username != null && PATTERN.matcher(username).matches();
    }
}
