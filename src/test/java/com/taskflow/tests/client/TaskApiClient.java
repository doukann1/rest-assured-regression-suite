package com.taskflow.tests.client;

import com.taskflow.api.model.CreateTaskRequest;
import com.taskflow.api.model.LoginRequest;
import com.taskflow.api.model.UpdateTaskRequest;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

/**
 * Service Object / API Client encapsulating TaskFlow HTTP endpoints.
 * Keeps endpoint paths and request construction separated from test assertions.
 */
public class TaskApiClient {

    public static final String HEALTH_ENDPOINT = "/api/health";
    public static final String LOGIN_ENDPOINT = "/api/auth/login";
    public static final String TASKS_ENDPOINT = "/api/tasks";
    public static final String TASK_BY_ID_ENDPOINT = "/api/tasks/{id}";

    private final RequestSpecification publicSpec;
    private final RequestSpecification authSpec;

    public TaskApiClient(RequestSpecification publicSpec, RequestSpecification authSpec) {
        this.publicSpec = publicSpec;
        this.authSpec = authSpec;
    }

    public Response getHealth() {
        return given()
                .spec(publicSpec)
                .when()
                .get(HEALTH_ENDPOINT);
    }

    public Response login(LoginRequest request) {
        return given()
                .spec(publicSpec)
                .body(request)
                .when()
                .post(LOGIN_ENDPOINT);
    }

    public Response getAllTasks() {
        return given()
                .spec(publicSpec)
                .when()
                .get(TASKS_ENDPOINT);
    }

    public Response getTasksFiltered(String status, String priority) {
        RequestSpecification spec = given().spec(publicSpec);
        if (status != null) {
            spec.queryParam("status", status);
        }
        if (priority != null) {
            spec.queryParam("priority", priority);
        }
        return spec.when().get(TASKS_ENDPOINT);
    }

    public Response getTaskById(Object id) {
        return given()
                .spec(publicSpec)
                .pathParam("id", id)
                .when()
                .get(TASK_BY_ID_ENDPOINT);
    }

    public Response createTask(CreateTaskRequest request) {
        return given()
                .spec(authSpec)
                .body(request)
                .when()
                .post(TASKS_ENDPOINT);
    }

    public Response createTaskWithoutAuth(CreateTaskRequest request) {
        return given()
                .spec(publicSpec)
                .body(request)
                .when()
                .post(TASKS_ENDPOINT);
    }

    public Response updateTask(long id, UpdateTaskRequest request) {
        return given()
                .spec(authSpec)
                .pathParam("id", id)
                .body(request)
                .when()
                .put(TASK_BY_ID_ENDPOINT);
    }

    public Response patchTask(long id, UpdateTaskRequest request) {
        return given()
                .spec(authSpec)
                .pathParam("id", id)
                .body(request)
                .when()
                .patch(TASK_BY_ID_ENDPOINT);
    }

    public Response deleteTask(long id) {
        return given()
                .spec(authSpec)
                .pathParam("id", id)
                .when()
                .delete(TASK_BY_ID_ENDPOINT);
    }
}
