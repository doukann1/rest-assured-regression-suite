package com.taskflow.tests.base;

import com.taskflow.api.model.LoginRequest;
import com.taskflow.api.server.TaskFlowServer;
import com.taskflow.tests.client.TaskApiClient;
import com.taskflow.tests.config.ConfigManager;
import com.taskflow.tests.reporting.ExtentReportExtension;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.util.Locale;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.lessThan;

/**
 * Base test class configuring Rest Assured specifications, SLA response-time thresholds,
 * authentication token acquisition, and embedded TaskFlow server lifecycle.
 */
@ExtendWith(ExtentReportExtension.class)
public abstract class BaseApiTest {

    static {
        // Prevents Turkish locale ('I' -> 'ı') from breaking Rest Assured's Status.FAILURE lookup
        Locale.setDefault(Locale.US);
    }

    private static TaskFlowServer embeddedServer;
    private static String resolvedBaseUrl;
    private static String authToken;

    protected static long maxResponseTimeMs;
    protected static RequestSpecification publicRequestSpec;
    protected static RequestSpecification authRequestSpec;
    protected static ResponseSpecification slaResponseSpec;
    protected static TaskApiClient apiClient;

    @BeforeAll
    static synchronized void initializeSuiteEnvironment() throws IOException {
        maxResponseTimeMs = ConfigManager.getMaxResponseTimeMs();

        if (resolvedBaseUrl == null) {
            String configuredUrl = ConfigManager.getBaseUrl();
            if (configuredUrl.isEmpty()) {
                embeddedServer = new TaskFlowServer();
                embeddedServer.start(0);
                resolvedBaseUrl = embeddedServer.getBaseUrl();
                Runtime.getRuntime().addShutdownHook(new Thread(() -> embeddedServer.stop()));
            } else {
                resolvedBaseUrl = configuredUrl;
            }
        }

        RestAssured.baseURI = resolvedBaseUrl;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails(LogDetail.ALL);

        publicRequestSpec = new RequestSpecBuilder()
                .setBaseUri(resolvedBaseUrl)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();

        if (authToken == null) {
            authToken = fetchAuthToken();
        }

        authRequestSpec = new RequestSpecBuilder()
                .setBaseUri(resolvedBaseUrl)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addHeader("Authorization", "Bearer " + authToken)
                .build();

        slaResponseSpec = new ResponseSpecBuilder()
                .expectResponseTime(lessThan(maxResponseTimeMs))
                .build();

        apiClient = new TaskApiClient(publicRequestSpec, authRequestSpec);
    }

    @BeforeEach
    void resetEmbeddedState() {
        if (embeddedServer != null) {
            embeddedServer.resetData();
        }
    }

    private static String fetchAuthToken() {
        LoginRequest credentials = new LoginRequest(
                ConfigManager.getAuthUsername(),
                ConfigManager.getAuthPassword()
        );
        return given()
                .spec(publicRequestSpec)
                .body(credentials)
                .when()
                .post(TaskApiClient.LOGIN_ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .path("token");
    }
}
