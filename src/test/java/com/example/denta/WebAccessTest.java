package com.example.denta;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:web;DB_CLOSE_DELAY=-1",
        "clinic.admin-password=local-test-fixture"
})
class WebAccessTest {
    @LocalServerPort int port;
    private final JsonMapper json = new JsonMapper();

    @Test
    void publicHomeAndScheduleButNoAnonymousVisitsOrUnprotectedWrites() throws Exception {
        try (var client = new Browser()) {
            assertTrue(client.get("/", 200).contains("<title>Denta - Запись на приём</title>"));
            assertTrue(client.get("/api/schedule", 200).contains("slots"));
            client.get("/api/schedule?date=bad", 400);
            client.get("/api/appointments", 401);
            client.get("/api/admin/treatments", 401);
            client.send("/api/register", "POST", "{}", 403);
        }
    }

    @Test
    void adminCanAssignAndRemoveTreatmentThroughSchedule() throws Exception {
        try (var admin = new Browser()) {
            admin.login("admin", "local-test-fixture");
            String offer = """
                    {"name":"Тестовая услуга","fee":950,"doctorIds":[1,2]}
                    """;
            String result = admin.send("/api/admin/treatments", "POST", offer, 201);
            int id = json.readTree(result).get("id").asInt();
            try {
                var doctors = json.readTree(admin.get("/api/schedule", 200)).get("doctors");
                for (var entry : doctors) {
                    var doctor = entry.get("doctor");
                    int doctorId = doctor.get("id").asInt();
                    boolean assigned = false;
                    for (var treatment : doctor.get("treatments")) {
                        if (treatment.get("id").asInt() == id) {
                            assertEquals(950, treatment.get("fee").asInt());
                            assigned = true;
                        }
                    }
                    assertEquals(doctorId == 1 || doctorId == 2, assigned);
                }
            } finally {
                admin.send("/api/admin/treatments/" + id, "DELETE", "", 204);
            }
        }
    }

    @Test
    void patientLoginBookingAndStaffManagement() throws Exception {
        try (var patient = new Browser(); var admin = new Browser()) {
            String pass = UUID.randomUUID().toString();
            patient.refreshToken();
            String registration = """
                    {"name":"Test Patient","phone":"+996000000010","password":"%s"}
                    """.formatted(pass);
            patient.send("/api/register", "POST", registration.replace("+996", "0"), 400);
            patient.send("/api/register", "POST", registration, 201);
            patient.send("/api/register", "POST", registration, 409);
            patient.login("%2B996000000010", pass);
            patient.get("/api/admin/treatments", 403);
            var date = LocalDate.now(ZoneId.of("Asia/Bishkek")).plusDays(2);
            String booking = """
                    {"doctorId":1,"treatmentId":1,"treatmentName":"Первичная консультация",
                     "fee":700,"startsAt":"%sT09:00:00"}
                    """.formatted(date);
            String overflow = booking.replace("\"doctorId\":1", "\"doctorId\":2147483648");
            patient.send("/api/appointments", "POST", overflow, 400);
            patient.send("/api/appointments/2147483648/cancel", "POST", "", 400);
            String missing = patient.send("/api/appointments/2147483647/cancel", "POST", "", 404);
            assertEquals("Запись не найдена.", json.readTree(missing).get("message").asString());
            String result = patient.send("/api/appointments", "POST", booking, 201);
            int id = json.readTree(result).get("id").asInt();
            assertTrue(id > 0);
            patient.send("/api/appointments", "POST", booking, 409);
            assertTrue(patient.get("/api/appointments", 200).contains("BOOKED"));
            admin.login("admin", "local-test-fixture");
            admin.get("/api/appointments", 403);
            assertTrue(admin.get("/api/admin/appointments?date=" + date, 200).contains("Test Patient"));
            admin.send("/api/admin/appointments/" + id, "PATCH", "{\"status\":\"CANCELLED\"}", 204);
            assertTrue(patient.get("/api/appointments", 200).contains("CANCELLED"));
            patient.send("/api/logout", "POST", "", 204);
            patient.get("/api/appointments", 401);
        }
    }

    private class Browser implements AutoCloseable {
        private final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        private String csrf;

        String get(String path, int expected) throws Exception {
            return send(path, "GET", "", expected);
        }

        void refreshToken() throws Exception {
            csrf = json.readTree(get("/api/session", 200)).get("csrf").asString();
        }

        void login(String username, String password) throws Exception {
            refreshToken();
            send("/api/login", "POST", "username=" + username + "&password=" + password, 204);
            refreshToken();
        }

        String send(String path, String method, String body, int expected) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", path.equals("/api/login")
                            ? "application/x-www-form-urlencoded" : "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
            if (csrf != null) request.header("X-CSRF-TOKEN", csrf);
            var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(expected, response.statusCode(), method + " " + path);
            return response.body();
        }

        @Override
        public void close() {
            client.close();
        }
    }
}
