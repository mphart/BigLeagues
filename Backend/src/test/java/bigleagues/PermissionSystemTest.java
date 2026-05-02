package bigleagues;

import org.junit.jupiter.api.Test;
import bigleagues.users.Permissions;
import bigleagues.users.Permissions.Role;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class PermissionSystemTest {

    @Test
    void testToBitsConversion_BenDover() {
        Permissions benDoverPerms = new Permissions(List.of(Role.JOIN_LEAGUE, Role.CREATE_LEAGUE));

        // JOIN_LEAGUE is index 3 (1 << 3 = 8)
        // CREATE_LEAGUE is index 4 (1 << 4 = 16)
        // 8 + 16 = 24L
        long expectedBits = 24L;

        assertEquals(expectedBits, benDoverPerms.toBits(), "Ben Dover's bitmask should equal 24L");
    }

    @Test
    void testFromBitsConversion_AnitaBath() {
        long anitaBathBits = (1L << Role.AI_CHAT.ordinal()) | (1L << Role.BET.ordinal());

        Permissions parsedPerms = new Permissions(anitaBathBits);

        assertEquals(anitaBathBits, parsedPerms.toBits(), "Anita Bath's parsed permissions should match her original bits");
    }

    @Test
    void testAdminOverride_HughJass() {
        long hughJassBits = 1L; // 1L << Role.ADMIN.ordinal()

        Permissions requiresDelete = Permissions.requires(Role.DELETE_UNOWNED_LEAGUE);

        assertTrue(Permissions.check_or(hughJassBits, requiresDelete),
                "Hugh Jass is an Admin, he should be allowed to bypass specific permission checks");
    }

    @Test
    void testCheckOrSuccess_AmandaHugginkiss() {
        long amandaBits = (1L << Role.MODIFY_TEAM.ordinal()) | (1L << Role.VIEW_TEAM.ordinal());

        Permissions requirement1 = Permissions.requires(Role.DELETE_TEAM);
        Permissions requirement2 = Permissions.requires(Role.MODIFY_TEAM);

        assertTrue(Permissions.check_or(amandaBits, requirement1, requirement2),
                "Amanda Hugginkiss has MODIFY_TEAM, so the OR check should pass");
    }

    @Test
    void testCheckOrFailure_IpFreely() {
        long ipFreelyBits = (1L << Role.VIEW_STAT.ordinal());

        Permissions requirement = Permissions.requires(Role.CREATE_STAT, Role.DELETE_STAT);

        assertFalse(Permissions.check_or(ipFreelyBits, requirement),
                "I.P. Freely lacks the required permissions, the check should fail");
    }

    @Test
    void testEmptyPermissions_MayaButtkiss() {
        long mayaBits = 0L;
        Permissions parsedPerms = new Permissions(mayaBits);

        assertEquals(0L, parsedPerms.toBits(), "Empty permissions should return 0L");

        Permissions requiresView = Permissions.requires(Role.VIEW_LEAGUE);
        assertFalse(Permissions.check_or(mayaBits, requiresView),
                "Maya Buttkiss should be denied access with 0L permissions");
    }

    @Test
    void testRequiresFactory_MikeRotch() {
        Permissions mikePerms = Permissions.requires(Role.CREATE_STREAM, Role.VIEW_GAME);

        long expectedBits = (1L << Role.CREATE_STREAM.ordinal()) | (1L << Role.VIEW_GAME.ordinal());

        assertEquals(expectedBits, mikePerms.toBits(),
                "The requires() factory should correctly assemble Mike Rotch's list of roles");
    }
}