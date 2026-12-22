package com.demo.demo_java_bff;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.client.RestClient;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final RestClient restClient;
    private final String apiKey;

    public DashboardController(@Value("${api.key.secreta}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder()
            .baseUrl("https://jsonplaceholder.typicode.com")
            .build();
    }

    // Records internos para leer solo lo necesario de las APIs externas
    private record ExternalUser(String name, Address address) {}
    private record Address(String city) {}
    private record ExternalPost(int id, String title, String body) {}

    @GetMapping
    public DashboardResponse obtenerDashboard() {
        // 1. Llamadas en paralelo a las 2 APIs externas (la clave secreta nunca sale del servidor)
        CompletableFuture<ExternalUser> userFuture = CompletableFuture.supplyAsync(() ->
            restClient.get()
                .uri("/users/1")
                .header("Authorization", "Bearer " + apiKey)
                .retrieve()
                .body(ExternalUser.class)
        );

        CompletableFuture<List<ExternalPost>> postsFuture = CompletableFuture.supplyAsync(() ->
            restClient.get()
                .uri("/posts?userId=1")
                .header("Authorization", "Bearer " + apiKey)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {})
        );

        CompletableFuture.allOf(userFuture, postsFuture).join();
        ExternalUser user = userFuture.join();
        List<ExternalPost> posts = postsFuture.join();

        // 2. Transformamos y recortamos los datos al contrato limpio (DashboardResponse)
        var perfil = new DashboardResponse.Perfil(
            user.name(),
            user.address().city()
        );

        var ultimosTitulos = posts.stream()
            .limit(3)
            .map(post -> new DashboardResponse.TituloResumen(post.id(), post.title()))
            .toList();

        return new DashboardResponse(perfil, ultimosTitulos, posts.size());
    }
}