package com.mes.common;

/**
 * 当前登录用户上下文（由拦截器写入，请求结束后清理）
 */
public final class AuthContext {

    public static class LoginUser {
        private final Long id;
        private final String username;
        private final String realName;
        private final String role;

        public LoginUser(Long id, String username, String realName, String role) {
            this.id = id;
            this.username = username;
            this.realName = realName;
            this.role = role;
        }

        public Long getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getRealName() {
            return realName;
        }

        public String getRole() {
            return role;
        }
    }

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static String name() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            return "system";
        }
        return user.getRealName() == null || user.getRealName().isEmpty()
                ? user.getUsername() : user.getRealName();
    }

    public static void require(String... roles) {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        for (String role : roles) {
            if (role.equals(user.getRole())) {
                return;
            }
        }
        throw new BizException(403, "当前账号没有操作权限");
    }

    public static void clear() {
        HOLDER.remove();
    }
}
