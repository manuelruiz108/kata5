package kata5;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class Main {
    private static final List<String> ROUTES = List.of(
            "/api/v1/fibonacci/",
            "/api/v2/fibonacci/"
    );

    public static void main(String[] args) throws InterruptedException {
        String baseUrl = args.length > 0 ? args[0] : "http://localhost:8080";
        int index = 0;
        try (HttpClient client = client()) {
            while (true) {
                String route = ROUTES.get(index % ROUTES.size());
                int terms = ThreadLocalRandom.current().nextInt(1, 48);
                HttpRequest request = request(baseUrl, route, terms);
                try {
                    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                    showResponse(route, response);
                } catch (IOException e) {
                    System.out.println("Route: " + route + " | Connection error: " + e.getMessage());
                }
                index++;
                Thread.sleep(300);
            }
        }
    }

    private static void showResponse(String route, HttpResponse<String> response) {
        String node = response.headers().firstValue("X-Node").orElse("unknown");
        if (response.statusCode() / 100 != 2) {
            System.out.println("Route: " + route + " | Error HTTP " + response.statusCode() + " | Node: " + node);
        } else {
            System.out.println("Route: " + route + " | Node: " + node + " | Body: " + response.body());
        }
    }

    private static HttpRequest request(String baseUrl, String route, int terms) {
        return HttpRequest.newBuilder(URI.create(baseUrl).resolve(route + "?n=" + terms))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
    }

    private static HttpClient client() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }
}