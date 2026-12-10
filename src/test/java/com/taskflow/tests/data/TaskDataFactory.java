package com.taskflow.tests.data;

import com.taskflow.api.model.CreateTaskRequest;
import com.taskflow.api.model.LoginRequest;
import com.taskflow.api.model.UpdateTaskRequest;

import java.util.UUID;

/**
 * Test data factory generating isolated, deterministic payloads for regression tests.
 */
public final class TaskDataFactory {

    private TaskDataFactory() {
    }

    public static LoginRequest validLogin(String username, String password) {
        return new LoginRequest(username, password);
    }

    public static LoginRequest invalidLogin() {
        return new LoginRequest("qa.engineer", "wrong-password-999");
    }

    public static CreateTaskRequest validCreateTask(String priority) {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        return new CreateTaskRequest(
                "API Otomasyon Gorevi - " + suffix,
                "Rest Assured POST istegi ile olusturulan regresyon test gorevi",
                priority,
                "qa.engineer"
        );
    }

    public static CreateTaskRequest blankTitleTask() {
        return new CreateTaskRequest(
                "   ",
                "Baslik bos oldugu icin 400 Bad Request donmelidir",
                "MEDIUM",
                "qa.engineer"
        );
    }

    public static CreateTaskRequest invalidPriorityTask() {
        return new CreateTaskRequest(
                "Gecersiz oncelik testi",
                "Oncelik alani gecersiz oldugunda 400 donmelidir",
                "CRITICAL_UNKNOWN",
                "qa.engineer"
        );
    }

    public static UpdateTaskRequest fullUpdateTask() {
        return new UpdateTaskRequest(
                "Guncellenmis Regresyon Gorevi",
                "PUT istegi ile tum alanlar basariyla guncellendi",
                "IN_PROGRESS",
                "HIGH",
                "admin"
        );
    }

    public static UpdateTaskRequest patchStatusToDone() {
        return new UpdateTaskRequest(
                null,
                null,
                "DONE",
                null,
                null
        );
    }
}
