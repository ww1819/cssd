package com.cssd.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceGuardTest {
    private static final String SECRET = "cssd-local-dev-jwt-secret-32bytes";

    @Test
    void rejectsBlankSecret() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new JwtService("  ", 12));
        assertTrue(ex.getMessage().contains("CSSD_JWT_SECRET"));
    }

    @Test
    void rejectsShortSecret() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 12));
        assertTrue(ex.getMessage().contains("32"));
    }

    @Test
    void issuesAndParsesToken() {
        JwtService jwt = new JwtService(SECRET, 12);
        LoginUser user = new LoginUser("sid", "ADMIN", "系统管理员", "admin", "dept", "org", "01", "admin");
        String token = jwt.issue(user);
        LoginUser parsed = jwt.parse(token);
        assertEquals("sid", parsed.getStaffId());
        assertEquals("ADMIN", parsed.getStaffNo());
        assertEquals("admin", parsed.getRole());
    }
}
