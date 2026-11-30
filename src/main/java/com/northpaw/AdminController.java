package com.northpaw;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ItemVariantRepository variantRepo;
    private final ItemRepository itemRepo;
    private final BrandRepository brandRepo;
    private final CategoryRepository categoryRepo;
    private final PetTypeRepository petTypeRepo;
    private final DistributionCentreRepository dcRepo;
    private final InventoryRepository inventoryRepo;

    public AdminController(ItemVariantRepository variantRepo,
                           ItemRepository itemRepo,
                           BrandRepository brandRepo,
                           CategoryRepository categoryRepo,
                           PetTypeRepository petTypeRepo,
                           DistributionCentreRepository dcRepo,
                           InventoryRepository inventoryRepo) {

        this.variantRepo = variantRepo;
        this.itemRepo = itemRepo;
        this.brandRepo = brandRepo;
        this.categoryRepo = categoryRepo;
        this.petTypeRepo = petTypeRepo;
        this.dcRepo = dcRepo;
        this.inventoryRepo = inventoryRepo;
    }

    // Admin dashboard
    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("variants", variantRepo.findAll());
        model.addAttribute("productCount", variantRepo.count());
        return "admin";
    }

    // Show edit form
    @GetMapping("/products/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {

        ItemVariant variant = variantRepo.findById(id).orElse(null);

        if (variant == null) {
            return "redirect:/admin";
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
    @Transactional
    public String updateProduct(@PathVariable Long id,
                                @Valid @ModelAttribute("productForm") ProductForm form,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirect) {

        ItemVariant variant = variantRepo.findById(id).orElse(null);

        if (variant == null) {
            return "redirect:/admin";
        }

        Brand brand = brandRepo.findById(form.getBrandId()).orElse(null);
        Category category = categoryRepo.findById(form.getCategoryId()).orElse(null);
        PetType petType = petTypeRepo.findById(form.getPetTypeId()).orElse(null);

        if (brand == null) {
            result.rejectValue("brandId", "invalid", "Please choose a valid brand.");
        }

        if (category == null) {
            result.rejectValue("categoryId", "invalid", "Please choose a valid category.");
        }

        if (petType == null) {
            result.rejectValue("petTypeId", "invalid", "Please choose a valid pet type.");
        }

        if (form.getSku() != null &&
                variantRepo.existsBySkuAndIdNot(form.getSku(), id)) {
            result.rejectValue("sku", "duplicate", "That SKU is already in use.");
        }

        if (form.getBarcode() != null &&
                variantRepo.existsByBarcodeAndIdNot(form.getBarcode(), id)) {
            result.rejectValue("barcode", "duplicate", "That barcode is already in use.");
        }

        List<DistributionCentre> selectedCentres = new ArrayList<>();

        if (form.getDcIds() != null) {
            for (Long dcId : new LinkedHashSet<>(form.getDcIds())) {
                DistributionCentre dc = dcRepo.findById(dcId).orElse(null);

                if (dc == null) {
                    result.rejectValue("dcIds", "invalid",
                            "Please choose valid distribution centres.");
                    break;
                }

                selectedCentres.add(dc);
            }
        }

        if (result.hasErrors()) {
            model.addAttribute("variantId", id);
            addDropdownLists(model);
            return "admin-edit";
        }

        // Update the main item information
        Item item = variant.getItem();

        item.setName(form.getName().trim());
        item.setDescription(form.getDescription());
        item.setBrand(brand);
        item.setCategory(category);
        item.setPetType(petType);

        itemRepo.save(item);

        // Update the variant information
        variant.setSku(form.getSku().trim());
        variant.setSize(form.getSize().trim());
        variant.setFlavour(form.getFlavour());
        variant.setBarcode(form.getBarcode());
        variant.setUnitPrice(form.getUnitPrice());

        variantRepo.save(variant);

        // Update the selected distribution centres.
        // Existing inventory quantities are preserved.
        List<Inventory> existingInventory =
                inventoryRepo.findByVariantId(id);

        for (Inventory inventory : existingInventory) {
            boolean stillSelected = selectedCentres.stream()
                    .anyMatch(dc -> dc.getId().equals(inventory.getDc().getId()));

            if (!stillSelected) {
                inventoryRepo.delete(inventory);
            }
        }

        for (DistributionCentre dc : selectedCentres) {
            boolean alreadyExists = existingInventory.stream()
                    .anyMatch(inventory ->
                            inventory.getDc().getId().equals(dc.getId()));

            if (!alreadyExists) {
                Inventory inventory = new Inventory();
                inventory.setVariant(variant);
                inventory.setDc(dc);
                inventory.setQuantityOnHand(0);
                inventoryRepo.save(inventory);
            }
        }

        redirect.addFlashAttribute("success", "Product updated successfully!");

        return "redirect:/admin";
    }

    // Delete a product variant and its inventory records
    @PostMapping("/products/delete/{id}")
    @Transactional
    public String deleteProduct(@PathVariable Long id,
                                RedirectAttributes redirect) {

        ItemVariant variant = variantRepo.findById(id).orElse(null);

        if (variant == null) {
            return "redirect:/admin";
        }

        List<Inventory> inventory =
                inventoryRepo.findByVariantId(id);

        inventoryRepo.deleteAll(inventory);
        variantRepo.delete(variant);

        // Keep the parent Item record so other variants can continue using it.

        redirect.addFlashAttribute("success", "Product variant deleted successfully!");

        return "redirect:/admin";
    }

    private void addDropdownLists(Model model) {
        model.addAttribute("brands", brandRepo.findAllByOrderByNameAsc());
        model.addAttribute("categories", categoryRepo.findAllByOrderByNameAsc());
        model.addAttribute("petTypes", petTypeRepo.findAllByOrderByNameAsc());
        model.addAttribute("centres", dcRepo.findAll(Sort.by("name")));
    }
}
