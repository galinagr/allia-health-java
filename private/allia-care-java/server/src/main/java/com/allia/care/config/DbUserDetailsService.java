package com.allia.care.config;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public class DbUserDetailsService implements UserDetailsService {

    private static final String USER_SQL = """
        SELECT username, password_hash, is_active
        FROM auth_users
        WHERE username = ?
        """;

    private static final String ROLE_SQL = """
        WITH user_roles AS (
            SELECT ugr.role_id
            FROM auth_user_global_roles ugr
            JOIN auth_users u ON u.id = ugr.user_id
            WHERE u.username = ?
            UNION
            SELECT uor.role_id
            FROM auth_user_org_roles uor
            JOIN auth_users u ON u.id = uor.user_id
            WHERE u.username = ?
        )
        SELECT DISTINCT r.name
        FROM auth_roles r
        JOIN user_roles ur ON ur.role_id = r.id
        """;

    private static final String SCOPE_SQL = """
        WITH user_roles AS (
            SELECT ugr.role_id
            FROM auth_user_global_roles ugr
            JOIN auth_users u ON u.id = ugr.user_id
            WHERE u.username = ?
            UNION
            SELECT uor.role_id
            FROM auth_user_org_roles uor
            JOIN auth_users u ON u.id = uor.user_id
            WHERE u.username = ?
        )
        SELECT DISTINCT s.name
        FROM auth_scopes s
        JOIN auth_role_scopes rs ON rs.scope_id = s.id
        JOIN user_roles ur ON ur.role_id = rs.role_id
        """;

    private final JdbcTemplate jdbcTemplate;

    public DbUserDetailsService(final JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(final String username) throws UsernameNotFoundException {
        final List<UserRow> users = jdbcTemplate.query(
            USER_SQL,
            (rs, rowNum) -> new UserRow(rs.getString("username"), rs.getString("password_hash"), rs.getBoolean("is_active")),
            username
        );

        if (users.isEmpty()) {
            throw new UsernameNotFoundException("Invalid username or password");
        }

        final UserRow user = users.getFirst();
        final Collection<GrantedAuthority> authorities = new LinkedHashSet<>();

        final List<String> roles = jdbcTemplate.query(ROLE_SQL, (rs, rowNum) -> rs.getString("name"), username, username);
        for (final String role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }

        final List<String> scopes = jdbcTemplate.query(SCOPE_SQL, (rs, rowNum) -> rs.getString("name"), username, username);
        for (final String scope : scopes) {
            authorities.add(new SimpleGrantedAuthority("SCOPE_" + scope));
        }

        return User.withUsername(user.username())
            .password(user.passwordHash())
            .authorities(authorities)
            .disabled(!user.active())
            .build();
    }

    private record UserRow(String username, String passwordHash, boolean active) {}
}
