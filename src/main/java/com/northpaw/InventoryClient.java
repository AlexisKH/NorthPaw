package com.northpaw;

import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * All calls to the inventory microservice. Every method can throw
 * RestClientException.
 */
@Component
public class InventoryClient {

    private final RestTemplate rest;
    private final String baseUrl;

    public InventoryClient(RestTemplateBuilder builder,
            @Value("${inventory.service.url}") String serviceUrl) {
        // short timeouts so a hung service cannot hang our pages
        this.rest = builder.setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(3)).build();
        this.baseUrl = serviceUrl + "/api/stock";
    }

    public StockSummary summary(String dc, String status) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(baseUrl + "/summary");
        if (dc != null && !dc.isBlank())
            uri.queryParam("dc", "{dc}");
        if (status != null && !status.isBlank())
            uri.queryParam("status", "{status}");
        Map<String, String> values = new HashMap<>();
        values.put("dc", dc);
        values.put("status", status);
        URI target = uri.encode().buildAndExpand(values).toUri();
        return require(rest.getForObject(target, StockSummary.class));
    }

    public List<StockItem> findBySku(String sku) {
        return List.of(require(rest.getForObject(baseUrl + "?sku={sku}", StockItem[].class, sku)));
    }

    public List<StockItem> findAll() {
        return List.of(require(rest.getForObject(baseUrl, StockItem[].class)));
    }

    public StockItem find(Long id) {
        return require(rest.getForObject(baseUrl + "/{id}", StockItem.class, id));
    }

    public void create(StockItem item) {
        rest.postForObject(baseUrl, item, StockItem.class);
    }

    public void update(StockItem item) {
        rest.put(baseUrl + "/{id}", item, item.id());
    }

    public void delete(Long id) {
        rest.delete(baseUrl + "/{id}", id);
    }

    /**
     * Makes the service's records (existing) match the catalogue (wanted), pairing
     * them by key.
     * Quantities of records that stay are kept. Returns the number of changes made.
     */
    public int reconcile(List<StockItem> existing, List<StockItem> wanted, Function<StockItem, String> key) {
        Map<String, StockItem> leftover = existing.stream()
                .collect(Collectors.toMap(key, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        List<StockItem> toCreate = new ArrayList<>();
        List<StockItem> toUpdate = new ArrayList<>();
        for (StockItem item : wanted) {
            StockItem current = leftover.remove(key.apply(item));
            if (current == null)
                toCreate.add(item);
            else if (!current.sameDetails(item))
                toUpdate.add(current.withDetailsOf(item));
        }
        // delete first so a renamed record cannot collide with a stale one
        for (StockItem stale : leftover.values())
            delete(stale.id());
        for (StockItem item : toUpdate)
            update(item);
        for (StockItem item : toCreate)
            create(item);
        return leftover.size() + toUpdate.size() + toCreate.size();
    }

    private static <T> T require(T body) {
        if (body == null)
            throw new RestClientException("Empty response from inventory service");
        return body;
    }
}
