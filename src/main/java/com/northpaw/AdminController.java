package com.northpaw;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ItemVariantRepository variantRepo;
    private final BrandRepository brandRepo;
    private final CategoryRepository categoryRepo;
    private final PetTypeRepository petTypeRepo;
    private final DistributionCentreRepository dcRepo;
    private final InventoryRepository inventoryRepo;
    private final ProductService productService;
    private final StockSync stockSync;

    public AdminController(ItemVariantRepository variantRepo, BrandRepository brandRepo,
            CategoryRepository categoryRepo, PetTypeRepository petTypeRepo,
            DistributionCentreRepository dcRepo, InventoryRepository inventoryRepo,
            ProductService productService, StockSync stockSync) {
        this.variantRepo = variantRepo;
        this.brandRepo = brandRepo;
        this.categoryRepo = categoryRepo;
        this.petTypeRepo = petTypeRepo;
        this.dcRepo = dcRepo;
        this.inventoryRepo = inventoryRepo;
        this.productService = productService;
        this.stockSync = stockSync;
    }

    // Admin dashboard: searchable and paged
    @GetMapping
    public String dashboard(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, Model model) {
        var variants = variantRepo.search(Search.pattern(q), null, null,
                PageRequest.of(Math.max(page, 0), 10, Sort.by("item.name").and(Sort.by("id"))));
        model.addAttribute("variants", variants);
        model.addAttribute("q", q);
        model.addAttribute("productCount", variantRepo.count());
        return "admin";
    }

    // Show edit form
    @GetMapping("/products/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {

        ItemVariant variant = variantRepo.findById(id).orElse(null);

        if (variant == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        ProductForm form = new ProductForm();

        form.setName(variant.getItem().getName());
        form.setDescription(variant.getItem().getDescription());
        form.setBrandId(variant.getItem().getBrand().getId());
        form.setCategoryId(variant.getItem().getCategory().getId());
        form.setPetTypeId(variant.getItem().getPetType().getId());

        form.setSku(variant.getSku());
        form.setSize(variant.getSize());
        form.setFlavour(variant.getFlavour());
        form.setBarcode(variant.getBarcode());
        form.setUnitPrice(variant.getUnitPrice());

        List<Long> dcIds = inventoryRepo.findByVariantId(id)
                .stream()
                .map(inventory -> inventory.getDc().getId())
                .toList();

        form.setDcIds(dcIds);

        model.addAttribute("productForm", form);
        model.addAttribute("variantId", id);
        addDropdownLists(model);

        return "admin-edit";
    }

    // Save edited product
    @PostMapping("/products/edit/{id}")
    public String updateProduct(@PathVariable Long id,
            @Valid @ModelAttribute("productForm") ProductForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {
        ItemVariant variant = variantRepo.findById(id).orElse(null);
        if (variant == null) {
            redirect.addFlashAttribute("warning", "That product no longer exists.");
            return "redirect:/admin";
        }
        productService.validate(form, result, id);
        if (result.hasErrors()) {
            model.addAttribute("variantId", id);
            addDropdownLists(model);
            return "admin-edit";
        }

        String oldSku = variant.getSku();
        ItemVariant saved = productService.update(id, form);
        boolean synced = stockSync.updated(oldSku, saved)
                && stockSync.refreshed(variantRepo.findByItemId(saved.getItem().getId()));

        redirect.addFlashAttribute("success", "Product updated successfully!");
        if (!synced)
            warnUnsynced(redirect);
        return "redirect:/admin";
    }

    // Delete a product variant and its inventory records
    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirect) {
        ItemVariant variant = variantRepo.findById(id).orElse(null);
        if (variant == null) {
            redirect.addFlashAttribute("warning", "That product no longer exists.");
            return "redirect:/admin";
        }
        String sku = variant.getSku();
        productService.delete(variant);
        redirect.addFlashAttribute("success", "Product variant deleted successfully!");
        if (!stockSync.deleted(sku))
            warnUnsynced(redirect);
        return "redirect:/admin";
    }

    private void warnUnsynced(RedirectAttributes redirect) {
        redirect.addFlashAttribute("warning",
                "The inventory service could not be updated. Use Sync on the Inventory page when it is back.");
    }

    private void addDropdownLists(Model model) {
        model.addAttribute("brands", brandRepo.findAllByOrderByNameAsc());
        model.addAttribute("categories", categoryRepo.findAllByOrderByNameAsc());
        model.addAttribute("petTypes", petTypeRepo.findAllByOrderByNameAsc());
        model.addAttribute("centres", dcRepo.findAll(Sort.by("name")));
    }
}
