package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.games.GameStatus;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class GameStatusEnumSystemTest {

    @Test
    @Order(1)
    void testFromString_exactMatch() {
        assertEquals(GameStatus.SCHEDULED, GameStatus.fromString("SCHEDULED"));
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("IN_PROGRESS"));
        assertEquals(GameStatus.COMPLETED, GameStatus.fromString("COMPLETED"));
    }

    @Test
    @Order(2)
    void testFromString_lowercase() {
        // "scheduled" should be uppercased and parsed
        assertEquals(GameStatus.SCHEDULED, GameStatus.fromString("scheduled"));
        assertEquals(GameStatus.COMPLETED, GameStatus.fromString("completed"));
    }

    @Test
    @Order(3)
    void testFromString_dashSeparator() {
        // Hyphen should be converted to underscore
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("in-progress"));
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("IN-PROGRESS"));
    }

    @Test
    @Order(4)
    void testFromString_spaceSeparator() {
        // Space should be converted to underscore
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("in progress"));
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("In Progress"));
    }

    @Test
    @Order(5)
    void testFromString_completeAlias() {
        // "COMPLETE" should be normalized to "COMPLETED"
        assertEquals(GameStatus.COMPLETED, GameStatus.fromString("complete"));
        assertEquals(GameStatus.COMPLETED, GameStatus.fromString("COMPLETE"));
    }

    @Test
    @Order(6)
    void testFromString_whitespaceTrimmed() {
        assertEquals(GameStatus.SCHEDULED, GameStatus.fromString("  SCHEDULED  "));
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.fromString("\tin progress\n"));
    }

    @Test
    @Order(7)
    void testFromString_nullThrows() {
        assertThrows(IllegalArgumentException.class, () -> GameStatus.fromString(null),
                "Null status should throw IllegalArgumentException");
    }

    @Test
    @Order(8)
    void testFromString_blankThrows() {
        assertThrows(IllegalArgumentException.class, () -> GameStatus.fromString(""),
                "Empty status should throw IllegalArgumentException");
        assertThrows(IllegalArgumentException.class, () -> GameStatus.fromString("   "),
                "Whitespace-only status should throw IllegalArgumentException");
    }

    @Test
    @Order(9)
    void testFromString_invalidValueThrows() {
        assertThrows(IllegalArgumentException.class, () -> GameStatus.fromString("HALFTIME"),
                "Unknown status should throw IllegalArgumentException");
        assertThrows(IllegalArgumentException.class, () -> GameStatus.fromString("NOT_A_REAL_STATUS"),
                "Garbage status should throw IllegalArgumentException");
    }

    @Test
    @Order(10)
    void testEnumValuesPresent() {
        // Exactly three statuses should exist - guards against accidental enum changes
        assertEquals(3, GameStatus.values().length, "GameStatus should have exactly 3 values");
    }
}