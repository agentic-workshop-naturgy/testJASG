package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ConflictException;
import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.SupplyPoint;
import com.naturgy.gas.repository.SupplyPointRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/gas/supply-points")
public class SupplyPointController {

    private final SupplyPointRepository repo;

    public SupplyPointController(SupplyPointRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<SupplyPoint> findAll() {
        return repo.findAll();
    }

    @GetMapping("/{cups}")
    public SupplyPoint findById(@PathVariable String cups) {
        return repo.findById(cups)
            .orElseThrow(() -> new ResourceNotFoundException("SupplyPoint not found: " + cups));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupplyPoint create(@Valid @RequestBody SupplyPoint sp) {
        if (repo.existsById(sp.getCups())) {
            throw new ConflictException("SupplyPoint already exists: " + sp.getCups());
        }
        return repo.save(sp);
    }

    @PutMapping("/{cups}")
    public SupplyPoint update(@PathVariable String cups, @Valid @RequestBody SupplyPoint sp) {
        if (!repo.existsById(cups)) {
            throw new ResourceNotFoundException("SupplyPoint not found: " + cups);
        }
        sp.setCups(cups);
        return repo.save(sp);
    }

    @DeleteMapping("/{cups}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String cups) {
        if (!repo.existsById(cups)) {
            throw new ResourceNotFoundException("SupplyPoint not found: " + cups);
        }
        repo.deleteById(cups);
    }
}
