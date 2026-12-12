package com.northpaw;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/**
 * Sends catalogue changes to the inventory service after they are saved here.
 */
@Service
public class StockSync {

    private static final Logger log = LoggerFactory.getLogger(StockSync.class);

    private final InventoryClient client;
    private final InventoryRepository inventoryRepo;

    public StockSync(InventoryClient client, InventoryRepository inventoryRepo) {
        this.client = client;
        this.inventoryRepo = inventoryRepo;
    }

    /**
     * A brand new product: clear any stale records for its SKU, then POST one per
     * centre.
     */
    public boolean created(ItemVariant variant) {
        return attempt(() -> client.reconcile(client.findBySku(variant.getSku()), List.of(), StockItem::dcName))
                && attempt(() -> wanted(variant.getId()).forEach(client::create));
    }

    public boolean updated(String oldSku, ItemVariant variant) {
        return attempt(() -> client.reconcile(client.findBySku(oldSku), wanted(variant.getId()), StockItem::dcName));
    }

    /** Other sizes share the product name, so refresh them after an edit. */
    public boolean refreshed(List<ItemVariant> variants) {
        return variants.stream().allMatch(v -> updated(v.getSku(), v));
    }

    public boolean deleted(String sku) {
        return attempt(() -> client.reconcile(client.findBySku(sku), List.of(), StockItem::dcName));
    }

    /** Repairs anything missed while the service was offline. */
    public int syncAll() {
        List<StockItem> wanted = inventoryRepo.findAll().stream().map(StockItem::of).toList();
        return client.reconcile(client.findAll(), wanted, s -> s.sku() + "|" + s.dcName());
    }

    private List<StockItem> wanted(Long variantId) {
        return inventoryRepo.findByVariantId(variantId).stream().map(StockItem::of).toList();
    }

    private boolean attempt(Runnable call) {
        try {
            call.run();
            return true;
        } catch (RestClientException e) {
            log.warn("Inventory service call failed: {}", e.getMessage());
            return false;
        }
    }
}
