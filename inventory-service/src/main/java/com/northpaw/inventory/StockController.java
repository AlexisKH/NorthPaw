package com.northpaw.inventory;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockRepository repo;

    public StockController(StockRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<StockResponse> list(@RequestParam(required = false) String sku) {
        List<StockRecord> records = sku == null ? repo.findAll() : repo.findBySku(sku);
        return records.stream().map(StockResponse::from).toList();
    }

    @GetMapping("/{id}")
    public StockResponse get(@PathVariable Long id) {
        return StockResponse.from(find(id));
    }

    @GetMapping("/summary")
    public StockSummary summary(@RequestParam(required = false) String dc,
            @RequestParam(required = false) StockStatus status) {
        return StockSummary.of(list(null), dc, status);
    }

    @PostMapping
    public ResponseEntity<StockResponse> create(@Valid @RequestBody StockRequest request) {
        if (repo.existsBySkuAndDcName(request.sku(), request.dcName()))
            throw duplicate();
        StockRecord record = new StockRecord();
        record.apply(request);
        repo.save(record);
        return ResponseEntity.created(URI.create("/api/stock/" + record.getId()))
                .body(StockResponse.from(record));
    }

    @PutMapping("/{id}")
    public StockResponse update(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        StockRecord record = find(id);
        if (repo.existsBySkuAndDcNameAndIdNot(request.sku(), request.dcName(), id))
            throw duplicate();
        record.apply(request);
        return StockResponse.from(repo.save(record));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        repo.delete(find(id));
    }

    // two requests can pass the duplicate check together; the unique constraint
    // catches that
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void conflict() {
    }

    private StockRecord find(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No stock record " + id));
    }

    private ResponseStatusException duplicate() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "That SKU already has a record at this centre");
    }
}
