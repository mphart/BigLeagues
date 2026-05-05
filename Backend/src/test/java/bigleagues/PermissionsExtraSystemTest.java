package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.users.Permissions;
import bigleagues.users.Permissions.Role;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class PermissionsExtraSystemTest {

    @Test
    @Order(1)
    void testFromBitsRoundTrip_OliverClothesoff() {
        // Build a bitmask manually for Oliver
        long oliverBits = (1L << Role.MODIFY_TEAM.ordinal())
                | (1L << Role.CREATE_GAME.ordinal())
                | (1L << Role.SETTLE_BET.ordinal());

        Permissions parsed = new Permissions(oliverBits);
        // Round trip: bits -> Permissions -> bits should equal original
        assertEquals(oliverBits, parsed.toBits(),
                "Bit-mask round-trip should preserve Oliver's exact set of roles");
    }

    @Test
    @Order(2)
    void testEmptyConstructor_BarbDwyer() {
        // Empty list of roles should yield 0 bits
        Permissions barbPerms = new Permissions(Collections.emptyList());
        assertEquals(0L, barbPerms.toBits(), "Empty role list should give 0L bitmask");
    }

    @Test
    @Order(3)
    void testZeroBitsParsesEmpty_LongJonSilver() {
        Permissions parsed = new Permissions(0L);
        assertEquals(0L, parsed.toBits(), "Zero-bit input should round-trip to zero");
    }

    @Test
    @Order(4)
    void testRequiresFactoryNoArgs_TessTickle() {
        // Calling requires() with no args should produce a 0-bit Permissions
        Permissions empty = Permissions.requires();
        assertEquals(0L, empty.toBits(),
                "requires() with no roles should be a 0-bit permission set");
    }

    @Test
    @Order(5)
    void testRequiresFactorySingleRole_HeyWoodJablowme() {
        Permissions onlyJoin = Permissions.requires(Role.JOIN_LEAGUE);
        long expected = 1L << Role.JOIN_LEAGUE.ordinal();
        assertEquals(expected, onlyJoin.toBits(),
                "requires() with one role should set exactly one bit");
    }

    @Test
    @Order(6)
    void testCheckOrAdminBypass_HollyWoodFlasher() {
        // Holly is an ADMIN - she should pass any check, even ones requiring nothing she has
        long adminBits = 1L << Role.ADMIN.ordinal();
        Permissions requiresNothingShe = Permissions.requires(
                Role.MANAGE_KEYS,
                Role.VIEW_REQUEST_LOGS,
                Role.MANAGE_DEPLOYMENT);

        assertTrue(Permissions.check_or(adminBits, requiresNothingShe),
                "ADMIN bit alone should bypass every specific permission check");
    }

    @Test
    @Order(7)
    void testCheckOrMultipleAlternatives_DewDropIn() {
        // Dew has VIEW_TEAM only. Check should pass if ANY of the alternatives match.
        long dewBits = 1L << Role.VIEW_TEAM.ordinal();

        Permissions altA = Permissions.requires(Role.DELETE_TEAM); // Dew lacks
        Permissions altB = Permissions.requires(Role.VIEW_TEAM);   // Dew has
        Permissions altC = Permissions.requires(Role.MODIFY_TEAM); // Dew lacks

        assertTrue(Permissions.check_or(dewBits, altA, altB, altC),
                "OR semantics should pass when at least one alternative matches");
    }

    @Test
    @Order(8)
    void testCheckOrAllMissing_PaigeTurner() {
        long paigeBits = 1L << Role.VIEW_LEAGUE.ordinal();

        Permissions reqA = Permissions.requires(Role.CREATE_LEAGUE);
        Permissions reqB = Permissions.requires(Role.MODIFY_LEAGUE);
        Permissions reqC = Permissions.requires(Role.DELETE_UNOWNED_LEAGUE);

        assertFalse(Permissions.check_or(paigeBits, reqA, reqB, reqC),
                "OR check should fail when none of the alternatives match");
    }

    @Test
    @Order(9)
    void testCheckOrCompositeAlternative_StanStill() {
        // A single Permissions object can hold multiple bits - check passes if user has ANY of them
        long stanBits = 1L << Role.VIEW_GAME.ordinal();

        Permissions composite = Permissions.requires(
                Role.CREATE_GAME, Role.MODIFY_GAME, Role.VIEW_GAME);

        assertTrue(Permissions.check_or(stanBits, composite),
                "OR check on composite Permissions should pass if user has any one bit");
    }

    @Test
    @Order(10)
    void testHighestOrdinalRole_AlPaca() {
        // VIEW_REQUIRED_STATS is one of the high-ordinal roles - make sure it round-trips correctly
        long alBits = 1L << Role.VIEW_REQUIRED_STATS.ordinal();
        Permissions parsed = new Permissions(alBits);

        assertEquals(alBits, parsed.toBits(),
                "High-ordinal roles should round-trip without truncation");
    }

    @Test
    @Order(11)
    void testFullBitmaskRoundTrip_PollyEster() {
        // Build a bitmask containing every defined role
        long allBits = 0L;
        for (Role r : Role.values()) {
            allBits |= (1L << r.ordinal());
        }

        Permissions parsed = new Permissions(allBits);
        assertEquals(allBits, parsed.toBits(),
                "Full all-roles bitmask should round-trip exactly");
    }

    @Test
    @Order(12)
    void testNonAdminCannotBypass_DonKey() {
        // Don has GRANT_ADMIN but NOT ADMIN itself - he should not bypass
        long donBits = 1L << Role.GRANT_ADMIN.ordinal();
        Permissions requiresAdminOnly = Permissions.requires(Role.MANAGE_DEPLOYMENT);

        assertFalse(Permissions.check_or(donBits, requiresAdminOnly),
                "GRANT_ADMIN alone should NOT confer admin bypass");
    }

    @Test
    @Order(13)
    void testListConstructor_RobBanks() {
        // Permissions(List<Role>) constructor coverage
        List<Role> robRoles = List.of(Role.CREATE_TEAM, Role.MODIFY_TEAM, Role.VIEW_TEAM);
        Permissions robPerms = new Permissions(robRoles);

        long expected = (1L << Role.CREATE_TEAM.ordinal())
                | (1L << Role.MODIFY_TEAM.ordinal())
                | (1L << Role.VIEW_TEAM.ordinal());

        assertEquals(expected, robPerms.toBits(),
                "List constructor should produce the OR of each role's bit");
    }
}