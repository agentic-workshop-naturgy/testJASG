package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ConflictException;
import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.GasConversionFactor;
import com.naturgy.gas.repository.GasConversionFactorRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/gas/conversion-factors")
public class GasConversionFactorController {

    private final GasConversionFactorRepository repo;

    public GasConversionFactorController(GasConversionFactorRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<GasConversionFactor> findAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public GasConversionFactor findById(@PathVariable Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("GasConversionFactor not found: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GasConversionFactor create(@Valid @RequestBody GasConversionFactor factor) {
        if (repo.findByZonaAndMes(factor.getZona(), factor.getMes()).isPresent()) {
            throw new ConflictException("Factor already exists for zona=" + factor.getZona()
                + " mes=" + factor.getMes());
        }
        return repo.save(factor);
    }

    @PutMapping("/{id}")
    public GasConversionFactor update(@PathVariable Long id, @Valid @RequestBody GasConversionFactor factor) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("GasConversionFactor not found: " + id);
        }
        factor.setId(id);
        return repo.save(factor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("GasConversionFactor not found: " + id);
        }
        repo.deleteById(id);
    }
}
