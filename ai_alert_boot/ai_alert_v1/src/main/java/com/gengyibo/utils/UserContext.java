package com.gengyibo.utils;

import lombok.Data;

public class UserContext {
    
    private static final ThreadLocal<UserInfo> threadLocal = new ThreadLocal<>();
    
    @Data
    public static class UserInfo {
        private Long userId;
        private String username;
        private String role;
        
        public UserInfo(Long userId, String username, String role) {
            this.userId = userId;
            this.username = username;
            this.role = role;
        }
    }
    
    public static void set(UserInfo userInfo) {
        threadLocal.set(userInfo);
    }
    
    public static UserInfo get() {
        return threadLocal.get();
    }
    
    public static Long getUserId() {
        UserInfo userInfo = threadLocal.get();
        return userInfo != null ? userInfo.getUserId() : null;
    }
    
    public static String getUsername() {
        UserInfo userInfo = threadLocal.get();
        return userInfo != null ? userInfo.getUsername() : null;
    }
    
    public static String getRole() {
        UserInfo userInfo = threadLocal.get();
        return userInfo != null ? userInfo.getRole() : null;
    }
    
    public static void clear() {
        threadLocal.remove();
    }
}
