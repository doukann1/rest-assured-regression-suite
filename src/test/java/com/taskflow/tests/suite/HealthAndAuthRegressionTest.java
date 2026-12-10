package com.taskflow.tests.suite;

import com.taskflow.api.model.LoginRequest;
import com.taskflow.api.model.LoginResponse;
import com.taskflow.tests.base.BaseApiTest;
import com.taskflow.tests.config.ConfigManager;
import com.taskflow.tests.data.TaskDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("smoke")
@Tag("regression")
@DisplayName("Health & Authentication Regresyon Testleri")
class HealthAndAuthRegressionTest extends BaseApiTest {

    @Test
    @DisplayName("GET /api/health - Servis saglik durumu, JSON semasi ve yanit suresi dogrulanmali")
    void shouldReturnUpStatusAndValidHealthSchemaWithinSla() {
        apiClient.getHealth()
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .header("X-Service-Version", equalTo("1.0.0"))
                .body("status", equalTo("UP"))
                .body("service", equalTo("taskflow-api"))
                .body("version", equalTo("1.0.0"))
                .body("taskCount", greaterThanOrEqualTo(3))
                .body(matchesJsonSchemaInClasspath("schemas/health-schema.json"));
    }

    @Test
    @DisplayName("POST /api/auth/login - Gecerli kullanici bilgileri ile Bearer token donmeli")
    void shouldAuthenticateSuccessfullyWithValidCredentials() {
        LoginRequest request = TaskDataFactory.validLogin(
                ConfigManager.getAuthUsername(),
                ConfigManager.getAuthPassword()
        );

        LoginResponse response = apiClient.login(request)
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("tokenType", equalTo("Bearer"))
                .body("username", equalTo(ConfigManager.getAuthUsername()))
                .body("token", not(emptyOrNullString()))
                .body("expiresInSeconds", greaterThan(0))
                .extract()
                .as(LoginResponse.class);

        assertNotNull(response.getToken(), "Token null olmamalidir");
        assertEquals("Bearer", response.getTokenType());
    }

    @Test
    @DisplayName("POST /api/auth/login - Hatali sifre ile 401 Unauthorized donmeli")
    void shouldRejectInvalidCredentialsWithUnauthorized() {
        apiClient.login(TaskDataFactory.invalidLogin())
                .then()
                .spec(slaResponseSpec)
                .statusCode(401)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"))
                .body("message", equalTo("Invalid username or password"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("POST /api/auth/login - Eksik kullanici adi ile 400 Bad Request donmeli")
    void shouldReturnBadRequestWhenLoginFieldsMissing() {
        apiClient.login(new LoginRequest("", ""))
                .then()
                .spec(slaResponseSpec)
                .statusCode(400)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }
}
