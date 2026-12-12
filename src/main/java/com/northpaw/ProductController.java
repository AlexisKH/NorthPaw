package com.northpaw;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProductController {

    private final BrandRepository brandRepo;
    private final CategoryRepository categoryRepo;
    private final PetTypeRepository petTypeRepo;
    private final ItemVariantRepository variantRepo;
    private final DistributionCentreRepository dcRepo;
    private final InventoryRepository inventoryRepo;
    private final ProductService productService;
    private final StockSync stockSync;

    public ProductController(BrandRepository brandRepo, CategoryRepository categoryRepo,
            PetTypeRepository petTypeRepo, ItemVariantRepository variantRepo, DistributionCentreRepository dcRepo,
            InventoryRepository inventoryRepo,
            ProductService productService, StockSync stockSync) {
        this.productService = productService;
        this.stockSync = stockSync;
        this.brandRepo = brandRepo;
        this.categoryRepo = categoryRepo;
        this.petTypeRepo = petTypeRepo;
        this.variantRepo = variantRepo;
        this.dcRepo = dcRepo;
        this.inventoryRepo = inventoryRepo;
    }

    // ---------- informational pages ---------

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("petTypes", petTypeRepo.findAllByOrderByNameAsc());
        model.addAttribute("productCount", variantRepo.count());
        model.addAttribute("brandCount", brandRepo.count());
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("productCount", variantRepo.count());
        model.addAttribute("brandCount", brandRepo.count());
        model.addAttribute("centreCount", dcRepo.count());
        return "about";
    }

    @GetMapping("/centres")
    public String centres(Model model) {
        model.addAttribute("centres", dcRepo.findAll(Sort.by("province", "city")));
        return "centres";
    }

    // ---------- list with filter, sort and paging ----------

    @GetMapping("/products")
    public String list(@RequestParam(required = false) String q,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) Long petTypeId,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        String sortField = "createdAt";
        if (sort.equals("name"))
            sortField = "item.name";
        if (sort.equals("price"))
            sortField = "unitPrice";
        Sort.Direction direction = dir.equals("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(Math.max(page, 0), 5, Sort.by(direction, sortField).and(Sort.by("id")));
        // search text: ignore blanks, otherwise match anywhere in name, brand or SKU
        String text = (q == null || q.isBlank()) ? null : q.trim();
        String pattern = Search.pattern(text);
        Page<ItemVariant> variants = variantRepo.search(pattern, brandId, petTypeId, pageable);

        // a page number past the end (for example an old bookmark) goes to the last
        // page
        if (variants.getTotalPages() > 0 && page >= variants.getTotalPages()) {
            variants = variantRepo.search(pattern, brandId, petTypeId,
                    pageable.withPage(variants.getTotalPages() - 1));
        }

        model.addAttribute("variants", variants);
        model.addAttribute("brands", brandRepo.findAllByOrderByNameAsc());
        model.addAttribute("petTypes", petTypeRepo.findAllByOrderByNameAsc());
        model.addAttribute("q", text);
        model.addAttribute("brandId", brandId);
        model.addAttribute("petTypeId", petTypeId);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        return "list";
    }

    // ---------- add product form ----------

    @GetMapping("/products/new")
    public String showForm(Model model) {
        model.addAttribute("productForm", new ProductForm());
        addDropdownLists(model);
        return "form";
    }

    @PostMapping("/products")
    public String saveProduct(@Valid @ModelAttribute("productForm") ProductForm form,
            BindingResult result, Model model, RedirectAttributes redirect) {
        productService.validate(form, result, null);
        if (result.hasErrors()) {
            addDropdownLists(model);
            return "form";
        }
        // the database transaction commits before the remote call
        ItemVariant variant = productService.create(form);
        redirect.addFlashAttribute("success", "Product saved.");
        if (!stockSync.created(variant)) {
            redirect.addFlashAttribute("warning",
                    "Stock records could not be sent to the inventory service. An admin can use Sync on the Inventory page later.");
        }
        return "redirect:/products/" + variant.getId();
    }

    // ---------- detail ----------

    @GetMapping("/products/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ItemVariant variant = variantRepo.findById(id).orElse(null);
        if (variant == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("variant", variant);
        model.addAttribute("stock", inventoryRepo.findByVariantId(id));
        return "detail";
    }

    private void addDropdownLists(Model model) {
        model.addAttribute("brands", brandRepo.findAllByOrderByNameAsc());
        model.addAttribute("categories", categoryRepo.findAllByOrderByNameAsc());
        model.addAttribute("petTypes", petTypeRepo.findAllByOrderByNameAsc());
        model.addAttribute("centres", dcRepo.findAll(Sort.by("name")));
    }
}
