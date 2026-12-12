package com.northpaw;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

/** Validation and database writes shared by the add and edit screens. */
@Service
public class ProductService {

    private final BrandRepository brandRepo;
    private final CategoryRepository categoryRepo;
    private final PetTypeRepository petTypeRepo;
    private final ItemRepository itemRepo;
    private final ItemVariantRepository variantRepo;
    private final DistributionCentreRepository dcRepo;
    private final InventoryRepository inventoryRepo;

    public ProductService(BrandRepository brandRepo, CategoryRepository categoryRepo,
            PetTypeRepository petTypeRepo, ItemRepository itemRepo,
            ItemVariantRepository variantRepo, DistributionCentreRepository dcRepo,
            InventoryRepository inventoryRepo) {
        this.brandRepo = brandRepo;
        this.categoryRepo = categoryRepo;
        this.petTypeRepo = petTypeRepo;
        this.itemRepo = itemRepo;
        this.variantRepo = variantRepo;
        this.dcRepo = dcRepo;
        this.inventoryRepo = inventoryRepo;
    }

    /** Checks that need the database. variantId is null when adding. */
    public void validate(ProductForm form, BindingResult result, Long variantId) {
        if (form.getBrandId() != null && !brandRepo.existsById(form.getBrandId()))
            result.rejectValue("brandId", "invalid", "Please choose a brand from the list.");
        if (form.getCategoryId() != null && !categoryRepo.existsById(form.getCategoryId()))
            result.rejectValue("categoryId", "invalid", "Please choose a category from the list.");
        if (form.getPetTypeId() != null && !petTypeRepo.existsById(form.getPetTypeId()))
            result.rejectValue("petTypeId", "invalid", "Please choose a pet type from the list.");
        if (form.getDcIds() != null && !form.getDcIds().stream().allMatch(id -> id != null && dcRepo.existsById(id)))
            result.rejectValue("dcIds", "invalid", "Please choose distribution centres from the list.");

        long id = variantId == null ? -1 : variantId;
        if (form.getSku() != null && variantRepo.existsBySkuAndIdNot(form.getSku(), id))
            result.rejectValue("sku", "duplicate", "That SKU is already in use.");
        if (form.getBarcode() != null && variantRepo.existsByBarcodeAndIdNot(form.getBarcode(), id))
            result.rejectValue("barcode", "duplicate", "That barcode is already in use.");
    }

    @Transactional
    public ItemVariant create(ProductForm form) {
        Item item = new Item();
        copy(form, item);
        itemRepo.save(item);
        ItemVariant variant = new ItemVariant();
        variant.setItem(item);
        copy(form, variant);
        variantRepo.save(variant);
        setCentres(variant, form.getDcIds());
        return variant;
    }

    @Transactional
    public ItemVariant update(Long variantId, ProductForm form) {
        ItemVariant variant = variantRepo.findById(variantId).orElseThrow();
        copy(form, variant.getItem());
        itemRepo.save(variant.getItem());
        copy(form, variant);
        variantRepo.save(variant);
        setCentres(variant, form.getDcIds());
        return variant;
    }

    @Transactional
    public void delete(ItemVariant variant) {
        Long itemId = variant.getItem().getId();
        inventoryRepo.deleteAll(inventoryRepo.findByVariantId(variant.getId()));
        variantRepo.delete(variant);
        // remove the parent item only when no other size or flavour uses it
        if (!variantRepo.existsByItemId(itemId))
            itemRepo.deleteById(itemId);
    }

    private void copy(ProductForm form, Item item) {
        item.setName(form.getName().trim());
        item.setDescription(clean(form.getDescription()));
        item.setBrand(brandRepo.findById(form.getBrandId()).orElseThrow());
        item.setCategory(categoryRepo.findById(form.getCategoryId()).orElseThrow());
        item.setPetType(petTypeRepo.findById(form.getPetTypeId()).orElseThrow());
    }

    private void copy(ProductForm form, ItemVariant variant) {
        variant.setSku(form.getSku());
        variant.setSize(form.getSize().trim());
        variant.setFlavour(clean(form.getFlavour()));
        variant.setBarcode(form.getBarcode());
        variant.setUnitPrice(form.getUnitPrice());
    }

    private void setCentres(ItemVariant variant, List<Long> dcIds) {
        Set<Long> wanted = new LinkedHashSet<>(dcIds);
        for (Inventory link : inventoryRepo.findByVariantId(variant.getId())) {
            if (!wanted.remove(link.getDc().getId()))
                inventoryRepo.delete(link);
        }
        for (Long dcId : wanted) {
            Inventory link = new Inventory();
            link.setVariant(variant);
            link.setDc(dcRepo.findById(dcId).orElseThrow());
            inventoryRepo.save(link);
        }
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
