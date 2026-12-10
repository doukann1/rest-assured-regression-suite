package com.taskflow.tests.suite;

import com.taskflow.api.model.CreateTaskRequest;
import com.taskflow.api.model.Task;
import com.taskflow.api.model.UpdateTaskRequest;
import com.taskflow.tests.base.BaseApiTest;
import com.taskflow.tests.data.TaskDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("regression")
@DisplayName("POST, PUT, PATCH, DELETE Regresyon Testleri")
class TaskPostAndLifecycleRegressionTest extends BaseApiTest {

    @Test
    @DisplayName("POST /api/tasks - Request body ile yeni gorev olusturma, Location basligi ve SLA kontrolu")
    void shouldCreateTaskWithJsonRequestBodyAndVerifyPersistence() {
        CreateTaskRequest requestBody = TaskDataFactory.validCreateTask("HIGH");

        Task createdTask = apiClient.createTask(requestBody)
                .then()
                .spec(slaResponseSpec)
                .statusCode(201)
                .time(lessThan(maxResponseTimeMs))
                .header("Location", containsString("/api/tasks/"))
                .body("id", notNullValue())
                .body("title", equalTo(requestBody.getTitle()))
                .body("description", equalTo(requestBody.getDescription()))
                .body("priority", equalTo("HIGH"))
                .body("status", equalTo("TODO"))
                .body("assignee", equalTo("qa.engineer"))
                .body(matchesJsonSchemaInClasspath("schemas/task-schema.json"))
                .extract()
                .as(Task.class);

        assertNotNull(createdTask.getId());
        assertEquals(requestBody.getTitle(), createdTask.getTitle());

        // Cross-check persistence via GET /api/tasks/{id}
        apiClient.getTaskById(createdTask.getId())
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("id", equalTo(createdTask.getId().intValue()))
                .body("title", equalTo(requestBody.getTitle()));
    }

    @ParameterizedTest(name = "Oncelik seviyesi: {0}")
    @ValueSource(strings = {"LOW", "MEDIUM", "HIGH"})
    @DisplayName("POST /api/tasks - Tum gecerli oncelik seviyeleri icin gorev olusturulabilmeli")
    void shouldCreateTaskForAllSupportedPriorities(String priority) {
        CreateTaskRequest requestBody = TaskDataFactory.validCreateTask(priority);

        apiClient.createTask(requestBody)
                .then()
                .spec(slaResponseSpec)
                .statusCode(201)
                .time(lessThan(maxResponseTimeMs))
                .body("priority", equalTo(priority))
                .body("status", equalTo("TODO"))
                .body(matchesJsonSchemaInClasspath("schemas/task-schema.json"));
    }

    @Test
    @DisplayName("POST /api/tasks - Bos baslik gonderildiginde 400 Bad Request donmeli")
    void shouldRejectBlankTitleOnCreate() {
        apiClient.createTask(TaskDataFactory.blankTitleTask())
                .then()
                .spec(slaResponseSpec)
                .statusCode(400)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body("message", containsString("title"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("POST /api/tasks - Gecersiz oncelik degeri ile 400 Bad Request donmeli")
    void shouldRejectInvalidPriorityOnCreate() {
        apiClient.createTask(TaskDataFactory.invalidPriorityTask())
                .then()
                .spec(slaResponseSpec)
                .statusCode(400)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body("message", containsString("Invalid priority"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("POST /api/tasks - Yetkilendirme tokeni olmadan 401 Unauthorized donmeli")
    void shouldRejectTaskCreationWithoutBearerToken() {
        apiClient.createTaskWithoutAuth(TaskDataFactory.validCreateTask("LOW"))
                .then()
                .spec(slaResponseSpec)
                .statusCode(401)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("E2E Yasam Dongusu - POST -> GET -> PUT -> PATCH -> DELETE -> GET(404) tam regresyon akisi")
    void shouldExecuteCompleteCrudLifecycleRegressionFlow() {
        // 1. Create via POST
        CreateTaskRequest createPayload = TaskDataFactory.validCreateTask("MEDIUM");
        Long createdId = apiClient.createTask(createPayload)
                .then()
                .spec(slaResponseSpec)
                .statusCode(201)
                .time(lessThan(maxResponseTimeMs))
                .extract()
                .jsonPath()
                .getLong("id");

        // 2. Full update via PUT
        UpdateTaskRequest putPayload = TaskDataFactory.fullUpdateTask();
        apiClient.updateTask(createdId, putPayload)
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("title", equalTo(putPayload.getTitle()))
                .body("status", equalTo("IN_PROGRESS"))
                .body("priority", equalTo("HIGH"))
                .body("assignee", equalTo("admin"))
                .body(matchesJsonSchemaInClasspath("schemas/task-schema.json"));

        // 3. Partial status update via PATCH
        apiClient.patchTask(createdId, TaskDataFactory.patchStatusToDone())
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo("DONE"))
                .body("title", equalTo(putPayload.getTitle()));

        // 4. Delete via DELETE
        apiClient.deleteTask(createdId)
                .then()
                .spec(slaResponseSpec)
                .statusCode(204)
                .time(lessThan(maxResponseTimeMs));

        // 5. Verify deletion via GET returning 404
        apiClient.getTaskById(createdId)
                .then()
                .spec(slaResponseSpec)
                .statusCode(404)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(404));
    }
}
