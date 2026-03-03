package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.Tax;
import com.naturgy.gas.repository.TaxRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/gas/taxes")
public class TaxController {

    private final TaxRepository repo;

    public TaxController(TaxRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Tax> findAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Tax findById(@PathVariable Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tax not found: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Tax create(@Valid @RequestBody Tax tax) {
        return repo.save(tax);
    }

    @PutMapping("/{id}")
    public Tax update(@PathVariable Long id, @Valid @RequestBody Tax tax) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Tax not found: " + id);
        }
        tax.setId(id);
        return repo.save(tax);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Tax not found: " + id);
        }
        repo.deleteById(id);
    }
}
