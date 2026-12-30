package ru.practicum.stat.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.backoff.FixedBackOffPolicy;
import org.springframework.retry.policy.MaxAttemptsRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import ru.practicum.stat.dto.EndpointHit;
import ru.practicum.stat.dto.ViewStats;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class StatClient {

    public static final String EVENT_URI = "/events";

    private final RestClient restClient;
    private final DiscoveryClient discoveryClient;
    private final RetryTemplate retryTemplate;
    private final String statsServiceId;
    private final String app;

    public StatClient(DiscoveryClient discoveryClient, String statsServiceId, String app) {
        this.restClient = RestClient.builder().build();
        this.discoveryClient = discoveryClient;
        this.statsServiceId = statsServiceId;
        this.app = app;
        this.retryTemplate = createRetryTemplate();
    }

    private RetryTemplate createRetryTemplate() {
        RetryTemplate template = new RetryTemplate();

        FixedBackOffPolicy fixedBackOffPolicy = new FixedBackOffPolicy();
        fixedBackOffPolicy.setBackOffPeriod(3000L);
        template.setBackOffPolicy(fixedBackOffPolicy);

        MaxAttemptsRetryPolicy retryPolicy = new MaxAttemptsRetryPolicy();
        retryPolicy.setMaxAttempts(3);
        template.setRetryPolicy(retryPolicy);

        return template;
    }

    private ServiceInstance getInstance() {
        try {
            return discoveryClient
                    .getInstances(statsServiceId)
                    .getFirst();
        } catch (Exception exception) {
            throw new StatsServerUnavailable(
                    "Ошибка обнаружения адреса сервиса статистики с id: " + statsServiceId,
                    exception
            );
        }
    }

    private URI makeUri(String path) {
        ServiceInstance instance = retryTemplate.execute(cxt -> getInstance());
        return URI.create("http://" + instance.getHost() + ":" + instance.getPort() + path);
    }

    public boolean saveHit(String ip, String uri) {
        return saveHit(EndpointHit.builder()
                .app(app)
                .uri(uri)
                .ip(ip)
                .timestamp(LocalDateTime.now())
                .build());
    }

    public boolean saveHit(EndpointHit hit) {
        try {
            ResponseEntity<Void> response = restClient.post()
                    .uri(makeUri("/hit"))
                    .body(hit)
                    .retrieve()
                    .toBodilessEntity();

            if (response.getStatusCode().equals(HttpStatus.CREATED)) {
                return true;
            } else {
                log.warn("Просмотр не учтен в статистике: app={}, status={}",
                        hit.getApp(),
                        response.getStatusCode());
                return false;
            }
        } catch (Exception e) {
            log.error("Ошибка при сохранении данных об просмотре: app={}, uri={}, error={}",
                    hit.getApp(),
                    hit.getUri(),
                    e.getMessage());
            return false;
        }
    }

    public List<ViewStats> getStats(String start, String end, List<String> uris, Boolean unique) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/stats")
                    .queryParam("start", start)
                    .queryParam("end", end)
                    .queryParam("unique", unique != null && unique);

            if (uris != null && !uris.isEmpty()) {
                for (String uri : uris) {
                    builder.queryParam("uris", uri);
                }
            }

            String path = builder.build().encode().toUriString();

            return restClient.get()
                    .uri(makeUri(path))
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ViewStats>>() {
                    });
        } catch (Exception e) {
            log.error("Ошибка при получении статистики: {}", e.getMessage());
            return List.of();
        }
    }
}
