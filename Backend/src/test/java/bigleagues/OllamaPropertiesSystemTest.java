package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import bigleagues.ai.OllamaProperties;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class OllamaPropertiesSystemTest {

    @Autowired
    private OllamaProperties ollamaProperties;

    @Test
    @Order(1)
    void testRecordAccessors_populatedFromConfig() {
        assertNotNull(ollamaProperties.baseUrl(), "baseUrl should be bound from properties");
        assertFalse(ollamaProperties.baseUrl().isBlank(),
                "baseUrl should not be blank");
        assertNotNull(ollamaProperties.model(), "model should be bound from properties");
    }

    @Test
    @Order(2)
    void testHasApiKey_falseWhenAbsent() {
        // Construct one explicitly so the test isn't tied to environment
        OllamaProperties noKey = new OllamaProperties(
                "http://example", "llama3.2", null,
                10000, 60, "You are an assistant.");
        assertFalse(noKey.hasApiKey(), "hasApiKey should return false when null");

        OllamaProperties blankKey = new OllamaProperties(
                "http://example", "llama3.2", "",
                10000, 60, "You are an assistant.");
        assertFalse(blankKey.hasApiKey(), "hasApiKey should return false when blank");

        OllamaProperties whitespace = new OllamaProperties(
                "http://example", "llama3.2", "    ",
                10000, 60, "You are an assistant.");
        assertFalse(whitespace.hasApiKey(),
                "hasApiKey should return false for whitespace-only key");
    }

    @Test
    @Order(3)
    void testHasApiKey_trueWhenPresent() {
        OllamaProperties withKey = new OllamaProperties(
                "http://example", "llama3.2", "sk-not-real-key",
                10000, 60, "You are an assistant.");
        assertTrue(withKey.hasApiKey(),
                "hasApiKey should return true when a real key is configured");
    }

    @Test
    @Order(4)
    void testRecordEqualityAndHashing() {
        OllamaProperties a = new OllamaProperties(
                "http://x", "m", "k", 1, 2, "p");
        OllamaProperties b = new OllamaProperties(
                "http://x", "m", "k", 1, 2, "p");

        assertEquals(a, b, "Records with identical components should be equal");
        assertEquals(a.hashCode(), b.hashCode(), "Equal records should hash the same");
    }

    @Test
    @Order(5)
    void testRecordToString_containsValues() {
        OllamaProperties props = new OllamaProperties(
                "http://x", "m", "k", 1, 2, "p");
        String s = props.toString();
        assertNotNull(s);
        assertTrue(s.contains("http://x"),
                "toString should include the baseUrl value");
    }

    @Test
    @Order(6)
    void testInequality() {
        OllamaProperties a = new OllamaProperties(
                "http://x", "m", "k", 1, 2, "p");
        OllamaProperties differentModel = new OllamaProperties(
                "http://x", "DIFFERENT", "k", 1, 2, "p");
        assertNotEquals(a, differentModel,
                "Records with differing components should NOT be equal");
    }
}