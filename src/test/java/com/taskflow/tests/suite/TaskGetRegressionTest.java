package com.taskflow.tests.suite;

import com.taskflow.api.model.Task;
import com.taskflow.tests.base.BaseApiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThan;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("smoke")
@Tag("regression")
@DisplayName("GET /api/tasks Regresyon Testleri")
class TaskGetRegressionTest extends BaseApiTest {

    @Test
    @DisplayName("GET /api/tasks - Tum gorev listesi, sema ve yanit suresi dogrulanmali")
    void shouldReturnAllSeededTasksWithinSla() {
        apiClient.getAllTasks()
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("$", hasSize(greaterThanOrEqualTo(3)))
                .body("[0].id", equalTo(1))
                .body("[0].priority", equalTo("HIGH"))
                .body(matchesJsonSchemaInClasspath("schemas/task-list-schema.json"));
    }

    @Test
    @DisplayName("GET /api/tasks?status=TODO - Durum filtresi yalnizca eslesen gorevleri donmeli")
    void shouldFilterTasksByStatus() {
        apiClient.getTasksFiltered("TODO", null)
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("$", hasSize(greaterThanOrEqualTo(1)))
                .body("status", everyItem(equalTo("TODO")))
                .body(matchesJsonSchemaInClasspath("schemas/task-list-schema.json"));
    }

    @Test
    @DisplayName("GET /api/tasks/{id} - Tekil gorev POJO donusumu ve beklenen alan kontrolleri")
    void shouldReturnSingleTaskByIdAndDeserializePojo() {
        Task task = apiClient.getTaskById(1L)
                .then()
                .spec(slaResponseSpec)
                .statusCode(200)
                .time(lessThan(maxResponseTimeMs))
                .body("id", equalTo(1))
                .body("status", equalTo("IN_PROGRESS"))
                .body("priority", equalTo("HIGH"))
                .body("assignee", equalTo("qa.engineer"))
                .body(matchesJsonSchemaInClasspath("schemas/task-schema.json"))
                .extract()
                .as(Task.class);

        assertEquals(1L, task.getId());
        assertEquals("HIGH", task.getPriority());
        assertFalse(task.getTitle().isBlank(), "Gorev basligi bos olmamalidir");
    }

    @Test
    @DisplayName("GET /api/tasks/999999 - Mevcut olmayan ID icin 404 Not Found donmeli")
    void shouldReturnNotFoundForNonExistentTaskId() {
        apiClient.getTaskById(999999L)
                .then()
                .spec(slaResponseSpec)
                .statusCode(404)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("path", equalTo("/api/tasks/999999"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("GET /api/tasks/abc - Sayisal olmayan ID icin 400 Bad Request donmeli")
    void shouldReturnBadRequestForMalformedTaskId() {
        apiClient.getTaskById("abc")
                .then()
                .spec(slaResponseSpec)
                .statusCode(400)
                .time(lessThan(maxResponseTimeMs))
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }
}
