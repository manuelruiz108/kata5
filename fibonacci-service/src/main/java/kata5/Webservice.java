package kata5;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class Webservice {
    private static final Gson GSON = new Gson();

    private final String id;
    private final String host;
    private final int port;
    private final String consul;
    private final String serviceName;

    public Webservice(String id, String host, int port, String consul, String serviceName) {
        this.id = id;
        this.host = host;
        this.port = port;
        this.consul = consul;
        this.serviceName = serviceName;
    }

    public void start() throws IOException, InterruptedException {
        Javalin app = Javalin.create(this::init).start(host, port);
        try {
            register();
            System.out.println("Registered: " + id + " (" + serviceName + ") at " + host() + ":" + port);
        } catch (IOException | InterruptedException | RuntimeException failure) {
            app.stop();
            throw failure;
        }
    }

    private void init(JavalinConfig config) {
        config.routes.get("/", this::fibonacci);
        config.routes.get("/health", this::health);
    }

    private void health(Context context) {
        context.result("OK");
    }

    private void fibonacci(Context context) {
        context.header("X-Node", id);
        String nParam = context.queryParam("n");
        if (nParam == null || nParam.isBlank()) {
            context.status(400).result("Missing query parameter 'n'");
            return;
        }

        int terms;
        try {
            terms = Integer.parseInt(nParam);
        } catch (NumberFormatException e) {
            context.status(400).result("Parameter 'n' must be an integer");
            return;
        }

        if (terms < 1 || terms > 47) {
            context.status(400).result("Parameter 'n' must be between 1 and 47");
            return;
        }

        context.contentType("application/json");
        context.result(GSON.toJson(fibonacci(terms)));
    }

    private int[] fibonacci(int n) {
        int[] result = new int[n];
        int a = 0;
        int b = 1;
        for (int i = 0; i < n; i++) {
            result[i] = a;
            a = b;
            b += result[i];
        }
        return result;
    }

    private void register() throws IOException, InterruptedException {
        try (HttpClient client = client()) {
            HttpResponse<String> response = client.send(requestWith(json()), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("Consul rechazó el registro (HTTP " + response.statusCode() + "): " + response.body());
            }
        }
    }

    private static HttpClient client() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    private HttpRequest requestWith(String json) {
        return HttpRequest.newBuilder(URI.create(consul).resolve("/v1/agent/service/register"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
    }

    private String host() {
        return isLocalHost() ? "host.docker.internal" : host;
    }

    private boolean isLocalHost() {
        return "localhost".equals(host) ||
                "127.0.0.1".equals(host) ||
                "0.0.0.0".equals(host);
    }

    private String healthUrl() {
        return "http://" + host() + ":" + port + "/health";
    }

    private String json() {
        return GSON.toJson(Map.of(
                "ID", id,
                "Name", serviceName,
                "Address", host(),
                "Port", port,
                "Check", Map.of(
                        "HTTP", healthUrl(),
                        "Interval", "5s",
                        "Timeout", "2s",
                        "DeregisterCriticalServiceAfter", "1m"
                )
        ));
    }
}