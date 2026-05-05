package com.bigleagues.data;

/**
 * Frontend mirror of the backend permission bit positions.
 */
public final class PermissionBits {
    private PermissionBits() {
    }

    public enum Role {
        ADMIN,
        GRANT_ADMIN,
        LIST_LEAGUES,
        JOIN_LEAGUE,
        CREATE_LEAGUE,
        DELETE_UNOWNED_LEAGUE,
        MODIFY_LEAGUE,
        AI_CHAT,
        BET,
        DELETE_TEAM,
        MODIFY_TEAM,
        VIEW_TEAM,
        CREATE_TEAM,
        CREATE_STAT,
        MODIFY_STAT,
        DELETE_STAT,
        VIEW_STAT,
        VIEW_LEAGUE,
        CREATE_STREAM,
        VIEW_LEAGUE_RULES,
        MODIFY_LEAGUE_RULES,
        VIEW_GAME,
        CREATE_GAME,
        MODIFY_GAME,
        DELETE_GAME,
        VIEW_REQUEST_LOGS,
        MANAGE_KEYS,
        VIEW_KEYS,
        MANAGE_DEPLOYMENT,
        SETTLE_BET,
        VIEW_REQUIRED_STATS
    }

    public static final Long BASIC_PERMISSIONS = requires(
            Role.LIST_LEAGUES,
            Role.JOIN_LEAGUE,
            Role.CREATE_LEAGUE,
            Role.AI_CHAT,
            Role.BET,
            Role.VIEW_TEAM,
            Role.CREATE_TEAM,
            Role.VIEW_LEAGUE_RULES,
            Role.VIEW_REQUIRED_STATS
    );

    public static Long requires(Role... roles) {
        long bits = 0L;
        if (roles == null) {
            return bits;
        }

        for (Role role : roles) {
            if (role != null) {
                bits |= 1L << role.ordinal();
            }
        }
        return bits;
    }
}
