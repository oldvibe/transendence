package ma.wcupatlas.modules;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.springframework.http.HttpHeaders;

public final class SessionTestSupport {
    private static final ObjectMapper JSON = new ObjectMapper();

    private SessionTestSupport() {
    }

    public static String loginCookie(int port, String email, String password) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String baseUrl = "http://localhost:" + port;
        HttpResponse<String> csrfResponse = client.send(HttpRequest.newBuilder(
                URI.create(baseUrl + "/api/v1/auth/csrf"))
            .GET()
            .build(), HttpResponse.BodyHandlers.ofString());
        if (csrfResponse.statusCode() != 200) {
            throw new IllegalStateException("CSRF bootstrap failed with status " + csrfResponse.statusCode());
        }
        JsonNode csrfBody = JSON.readTree(csrfResponse.body());
        String csrfToken = csrfBody.path("token").asText();
        if (csrfToken.isBlank()) {
            throw new IllegalStateException("CSRF bootstrap did not return a token");
        }
        String csrfCookie = cookieValue(csrfResponse, "XSRF-TOKEN");
        if (!csrfToken.equals(csrfCookie)) {
            throw new IllegalStateException("CSRF cookie did not match the bootstrap token");
        }

        HttpResponse<String> loginResponse = client.send(HttpRequest.newBuilder(
                URI.create(baseUrl + "/api/v1/auth/login"))
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .header(HttpHeaders.COOKIE, "XSRF-TOKEN=" + csrfCookie)
            .header("X-XSRF-TOKEN", csrfToken)
            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(
                Map.of("email", email, "password", password))))
            .build(), HttpResponse.BodyHandlers.ofString());
        if (loginResponse.statusCode() != 200) {
            throw new IllegalStateException("Session test login failed with status "
                + loginResponse.statusCode() + ": " + loginResponse.body());
        }
        return "JSESSIONID=" + cookieValue(loginResponse, "JSESSIONID");
    }

    public static String cookieValue(HttpResponse<?> response, String name) {
        String cookie = setCookie(response, name).split(";", 2)[0];
        return cookie.substring(name.length() + 1);
    }

    public static String setCookie(HttpResponse<?> response, String name) {
        return response.headers().allValues(HttpHeaders.SET_COOKIE).stream()
            .filter(value -> value.startsWith(name + "="))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Missing " + name + " cookie"));
    }
}
