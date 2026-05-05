package bigleagues;

import org.junit.jupiter.api.*;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class RequestIdFilterSystemTest {

    @LocalServerPort
    private int port;

    private static final String REQUEST_ID_HEADER = "X-Request-ID";

    @BeforeAll
    void setup() {
        RestAssured.port = port;
    }

    @Test
    @Order(1)
    void testResponseContainsRequestIdHeader() {
        Response response = given()
            .when()
            .get("/any-endpoint")
            .then()
            .extract().response();

        String requestId = response.getHeader(REQUEST_ID_HEADER);

        assertNotNull(requestId, "Response should contain X-Request-ID header");
        assertFalse(requestId.isBlank(), "X-Request-ID should not be empty");
    }

    @Test
    @Order(2)
    void testEachRequestHasUniqueId() {
        String firstId = given()
            .when()
            .get("/any-endpoint")
            .then()
            .extract().header(REQUEST_ID_HEADER);

        String secondId = given()
            .when()
            .get("/any-endpoint")
            .then()
            .extract().header(REQUEST_ID_HEADER);

        assertNotEquals(firstId, secondId, "Subsequent requests should have unique IDs");
    }

    @Test
    @Order(3)
    void testMdcIsClearedAfterRequest() {
        given()
            .when()
            .get("/any-endpoint")
            .then()
            .statusCode(404); 
        assertNull(MDC.get("rid"), "MDC 'rid' should be null after request completion");
    }
}
