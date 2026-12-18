package com.huohuohuo.forum.util;

public final class PasswordPolicy {

    private static final String STRONG_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[a-zA-Z\\d]{8,20}$";

    private PasswordPolicy() {
    }

    public static boolean isStrong(String password) {
        return password != null && password.matches(STRONG_PASSWORD);
    }
}
