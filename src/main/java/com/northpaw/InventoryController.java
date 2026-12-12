package com.northpaw;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/inventory")
public class InventoryController {

    private static final String OFFLINE = "The inventory service is unavailable. The catalogue still works; please try again shortly.";

    private final InventoryClient client;
    private final StockSync sync;
    private final DistributionCentreRepository dcRepo;

    public InventoryController(InventoryClient client, StockSync sync, DistributionCentreRepository dcRepo) {
        this.client = client;
        this.sync = sync;
        this.dcRepo = dcRepo;
    }

    @GetMapping
    public String dashboard(@RequestParam(required = false) String dc,
            @RequestParam(required = false) String status,
            Model model) {
        if (status != null && !status.matches("OUT|LOW|OK"))
            status = null;
        model.addAttribute("dc", dc);
        model.addAttribute("status", status);
        model.addAttribute("centres", dcRepo.findAll(Sort.by("name")));
        try {
            model.addAttribute("summary", client.summary(dc, status));
        } catch (RestClientException e) {
            model.addAttribute("offline", OFFLINE);
        }
        return "inventory";
    }

    @PostMapping("/{id}")
    public String updateLevels(@PathVariable Long id,
            @RequestParam int quantity,
            @RequestParam int reorderLevel,
            RedirectAttributes redirect) {
        if (quantity < 0 || quantity > 1_000_000 || reorderLevel < 0 || reorderLevel > 1_000_000) {
            redirect.addFlashAttribute("warning", "Enter whole numbers from 0 to 1,000,000.");
            return "redirect:/inventory";
        }
        try {
            client.update(client.find(id).withLevels(quantity, reorderLevel));
            redirect.addFlashAttribute("success", "Stock levels updated.");
        } catch (HttpClientErrorException.NotFound e) {
            redirect.addFlashAttribute("warning", "That stock record no longer exists.");
        } catch (RestClientException e) {
            redirect.addFlashAttribute("warning", OFFLINE);
        }
        return "redirect:/inventory";
    }

    @PostMapping("/sync")
    public String syncAll(RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("success", "Sync complete: " + sync.syncAll() + " record(s) changed.");
        } catch (RestClientException e) {
            redirect.addFlashAttribute("warning", OFFLINE);
        }
        return "redirect:/inventory";
    }
}
