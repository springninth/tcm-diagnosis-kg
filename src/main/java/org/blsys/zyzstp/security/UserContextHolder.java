package org.blsys.zyzstp.security;

/**
 * ThreadLocal 用户上下文持有者
 */
public class UserContextHolder {

    private static final ThreadLocal<UserContext> CONTEXT = new ThreadLocal<>();

    public static void setContext(UserContext context) {
        CONTEXT.set(context);
    }

    public static UserContext getContext() {
        return CONTEXT.get();
    }

    public static Long getUserId() {
        UserContext context = getContext();
        return context != null ? context.getUserId() : null;
    }

    public static String getUsername() {
        UserContext context = getContext();
        return context != null ? context.getUsername() : null;
    }

    public static boolean hasRole(String role) {
        UserContext context = getContext();
        if (context == null || context.getRoles() == null) {
            return false;
        }
        return context.getRoles().contains(role);
    }

    public static boolean hasAnyRole(String... roles) {
        UserContext context = getContext();
        if (context == null || context.getRoles() == null) {
            return false;
        }
        for (String role : roles) {
            if (context.getRoles().contains(role)) {
                return true;
            }
        }
        return false;
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
