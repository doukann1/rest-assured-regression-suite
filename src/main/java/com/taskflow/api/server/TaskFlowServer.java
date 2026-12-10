package com.taskflow.api.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.taskflow.api.model.CreateTaskRequest;
import com.taskflow.api.model.ErrorResponse;
import com.taskflow.api.model.HealthResponse;
import com.taskflow.api.model.LoginRequest;
import com.taskflow.api.model.LoginResponse;
import com.taskflow.api.model.Task;
import com.taskflow.api.model.UpdateTaskRequest;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lightweight embedded REST API server for TaskFlow.
 * Provides deterministic, stateful CRUD endpoints for automated regression testing
 * and can also be launched standalone via {@link #main(String[])}.
 */
public class TaskFlowServer {

    private static final String SERVICE_NAME = "taskflow-api";
    private static final String SERVICE_VERSION = "1.0.0";
    private static final long TOKEN_TTL_SECONDS = 3600L;

    private static final Set<String> VALID_STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE");
    private static final Set<String> VALID_PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH");
    private static final Map<String, String> USERS = Map.of(
            "qa.engineer", "test123",
            "admin", "admin123"
    );

    private final ObjectMapper objectMapper;
    private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
    private final Map<String, String> activeTokens = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    private HttpServer server;
    private int port;

    public TaskFlowServer() {
        this.objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        seedInitialData();
    }

    /**
     * Starts the HTTP server on the requested port (0 selects an available ephemeral port).
     */
    public void start(int requestedPort) throws IOException {
        if (server != null) {
            return;
        }
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", requestedPort), 0);
        server.createContext("/api/health", this::handleHealth);
        server.createContext("/api/auth/login", this::handleLogin);
        server.createContext("/api/tasks", this::handleTasks);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        this.port = server.getAddress().getPort();
    }

    /**
     * Stops the HTTP server cleanly.
     */
    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public int getPort() {
        return port;
    }

    public String getBaseUrl() {
        return "http://127.0.0.1:" + port;
    }

    /**
     * Resets in-memory tasks to the deterministic baseline seed state.
     */
    public synchronized void resetData() {
        tasks.clear();
        idSequence.set(0);
        seedInitialData();
    }

    private void seedInitialData() {
        createSeedTask(
                "Regresyon test planinin hazirlanmasi",
                "Tum kritik API uclari icin pozitif ve negatif senaryolarin tanimlanmasi",
                "IN_PROGRESS",
                "HIGH",
                "qa.engineer"
        );
        createSeedTask(
                "JSON Schema dogrulamasinin eklenmesi",
                "TaskFlow API cevaplarinin sozlesme semalarina uygunlugunun dogrulanmasi",
                "TODO",
                "MEDIUM",
                "qa.engineer"
        );
        createSeedTask(
                "CI/CD pipeline entegrasyonu",
                "GitHub Actions uzerinde otomatik Maven test kosumunun yapilandirilmasi",
                "DONE",
                "LOW",
                "admin"
        );
    }

    private void createSeedTask(String title, String description, String status, String priority, String assignee) {
        long id = idSequence.incrementAndGet();
        String now = Instant.now().toString();
        tasks.put(id, new Task(id, title, description, status, priority, assignee, now, now));
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendError(exchange, 405, "Method Not Allowed", "Only GET is supported on /api/health", path);
            return;
        }
        HealthResponse health = new HealthResponse(
                "UP",
                SERVICE_NAME,
                SERVICE_VERSION,
                tasks.size(),
                Instant.now().toString()
        );
        sendJson(exchange, 200, health);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendError(exchange, 405, "Method Not Allowed", "Only POST is supported on /api/auth/login", path);
            return;
        }

        LoginRequest request = readJsonBody(exchange, LoginRequest.class);
        if (request == null || isBlank(request.getUsername()) || isBlank(request.getPassword())) {
            sendError(exchange, 400, "Bad Request", "Username and password are required", path);
            return;
        }

        String expectedPassword = USERS.get(request.getUsername());
        if (expectedPassword == null || !expectedPassword.equals(request.getPassword())) {
            sendError(exchange, 401, "Unauthorized", "Invalid username or password", path);
            return;
        }

        String token = "tf-" + UUID.randomUUID();
        activeTokens.put(token, request.getUsername());
        LoginResponse response = new LoginResponse(token, "Bearer", TOKEN_TTL_SECONDS, request.getUsername());
        sendJson(exchange, 200, response);
    }

    private void handleTasks(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();

        if ("/api/tasks".equals(path) || "/api/tasks/".equals(path)) {
            switch (method) {
                case "GET" -> handleListTasks(exchange);
                case "POST" -> handleCreateTask(exchange);
                default -> sendError(exchange, 405, "Method Not Allowed",
                        "Unsupported method " + method + " on /api/tasks", path);
            }
            return;
        }

        if (!path.startsWith("/api/tasks/")) {
            sendError(exchange, 404, "Not Found", "Endpoint not found", path);
            return;
        }

        String idPart = path.substring("/api/tasks/".length());
        if (idPart.contains("/") || idPart.isEmpty()) {
            sendError(exchange, 404, "Not Found", "Endpoint not found", path);
            return;
        }

        Long taskId = parseId(idPart);
        if (taskId == null) {
            sendError(exchange, 400, "Bad Request", "Task ID must be a positive integer: " + idPart, path);
            return;
        }

        switch (method) {
            case "GET" -> handleGetTaskById(exchange, taskId);
            case "PUT" -> handleUpdateTask(exchange, taskId, false);
            case "PATCH" -> handleUpdateTask(exchange, taskId, true);
            case "DELETE" -> handleDeleteTask(exchange, taskId);
            default -> sendError(exchange, 405, "Method Not Allowed",
                    "Unsupported method " + method + " on /api/tasks/{id}", path);
        }
    }

    private void handleListTasks(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQueryParams(exchange.getRequestURI().getRawQuery());
        String statusFilter = query.get("status");
        String priorityFilter = query.get("priority");
        String path = exchange.getRequestURI().getPath();

        if (statusFilter != null && !VALID_STATUSES.contains(statusFilter.toUpperCase())) {
            sendError(exchange, 400, "Bad Request", "Invalid status filter: " + statusFilter, path);
            return;
        }
        if (priorityFilter != null && !VALID_PRIORITIES.contains(priorityFilter.toUpperCase())) {
            sendError(exchange, 400, "Bad Request", "Invalid priority filter: " + priorityFilter, path);
            return;
        }

        List<Task> filtered = tasks.values().stream()
                .filter(task -> statusFilter == null || task.getStatus().equalsIgnoreCase(statusFilter))
                .filter(task -> priorityFilter == null || task.getPriority().equalsIgnoreCase(priorityFilter))
                .sorted(Comparator.comparingLong(Task::getId))
                .toList();

        sendJson(exchange, 200, filtered);
    }

    private void handleGetTaskById(HttpExchange exchange, long taskId) throws IOException {
        Task task = tasks.get(taskId);
        if (task == null) {
            sendError(exchange, 404, "Not Found", "Task not found with id: " + taskId,
                    exchange.getRequestURI().getPath());
            return;
        }
        sendJson(exchange, 200, task);
    }

    private void handleCreateTask(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!isAuthorized(exchange)) {
            sendError(exchange, 401, "Unauthorized", "Valid Bearer token is required", path);
            return;
        }

        CreateTaskRequest request = readJsonBody(exchange, CreateTaskRequest.class);
        if (request == null || isBlank(request.getTitle())) {
            sendError(exchange, 400, "Bad Request", "Field 'title' must not be blank", path);
            return;
        }

        String priority = isBlank(request.getPriority()) ? "MEDIUM" : request.getPriority().toUpperCase();
        if (!VALID_PRIORITIES.contains(priority)) {
            sendError(exchange, 400, "Bad Request",
                    "Invalid priority '" + request.getPriority() + "'. Allowed: LOW, MEDIUM, HIGH", path);
            return;
        }

        long id = idSequence.incrementAndGet();
        String now = Instant.now().toString();
        Task created = new Task(
                id,
                request.getTitle().trim(),
                request.getDescription() == null ? "" : request.getDescription().trim(),
                "TODO",
                priority,
                isBlank(request.getAssignee()) ? "unassigned" : request.getAssignee().trim(),
                now,
                now
        );
        tasks.put(id, created);
        exchange.getResponseHeaders().add("Location", "/api/tasks/" + id);
        sendJson(exchange, 201, created);
    }

    private void handleUpdateTask(HttpExchange exchange, long taskId, boolean partial) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!isAuthorized(exchange)) {
            sendError(exchange, 401, "Unauthorized", "Valid Bearer token is required", path);
            return;
        }

        Task existing = tasks.get(taskId);
        if (existing == null) {
            sendError(exchange, 404, "Not Found", "Task not found with id: " + taskId, path);
            return;
        }

        UpdateTaskRequest request = readJsonBody(exchange, UpdateTaskRequest.class);
        if (request == null) {
            sendError(exchange, 400, "Bad Request", "Request body must be valid JSON", path);
            return;
        }

        if (!partial && isBlank(request.getTitle())) {
            sendError(exchange, 400, "Bad Request", "Field 'title' is required for PUT updates", path);
            return;
        }

        String nextStatus = existing.getStatus();
        if (!isBlank(request.getStatus())) {
            nextStatus = request.getStatus().toUpperCase();
            if (!VALID_STATUSES.contains(nextStatus)) {
                sendError(exchange, 400, "Bad Request", "Invalid status: " + request.getStatus(), path);
                return;
            }
        }

        String nextPriority = existing.getPriority();
        if (!isBlank(request.getPriority())) {
            nextPriority = request.getPriority().toUpperCase();
            if (!VALID_PRIORITIES.contains(nextPriority)) {
                sendError(exchange, 400, "Bad Request", "Invalid priority: " + request.getPriority(), path);
                return;
            }
        }

        Task updated = new Task(
                existing.getId(),
                isBlank(request.getTitle()) ? existing.getTitle() : request.getTitle().trim(),
                request.getDescription() != null ? request.getDescription().trim() : existing.getDescription(),
                nextStatus,
                nextPriority,
                isBlank(request.getAssignee()) ? existing.getAssignee() : request.getAssignee().trim(),
                existing.getCreatedAt(),
                Instant.now().toString()
        );
        tasks.put(taskId, updated);
        sendJson(exchange, 200, updated);
    }

    private void handleDeleteTask(HttpExchange exchange, long taskId) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!isAuthorized(exchange)) {
            sendError(exchange, 401, "Unauthorized", "Valid Bearer token is required", path);
            return;
        }

        Task removed = tasks.remove(taskId);
        if (removed == null) {
            sendError(exchange, 404, "Not Found", "Task not found with id: " + taskId, path);
            return;
        }

        exchange.getResponseHeaders().add("X-Service-Version", SERVICE_VERSION);
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private boolean isAuthorized(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        return activeTokens.containsKey(token);
    }

    private <T> T readJsonBody(HttpExchange exchange, Class<T> type) {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            if (bytes.length == 0) {
                return null;
            }
            return objectMapper.readValue(bytes, type);
        } catch (IOException e) {
            return null;
        }
    }

    private void sendError(HttpExchange exchange, int status, String error, String message, String path)
            throws IOException {
        sendJson(exchange, status, new ErrorResponse(Instant.now().toString(), status, error, message, path));
    }

    private void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = objectMapper.writeValueAsBytes(payload);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("X-Service-Version", SERVICE_VERSION);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Long parseId(String value) {
        try {
            long parsed = Long.parseLong(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> params = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            }
        }
        return params;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * Launches TaskFlow API standalone on port 8080 (or port passed as first CLI arg).
     */
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        TaskFlowServer server = new TaskFlowServer();
        server.start(port);
        System.out.println("TaskFlow REST API is running at " + server.getBaseUrl());
    }
}
