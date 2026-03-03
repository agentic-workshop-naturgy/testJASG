package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ConflictException;
import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.GasTariff;
import com.naturgy.gas.repository.GasTariffRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/gas/tariffs")
public class GasTariffController {

    private final GasTariffRepository repo;

    public GasTariffController(GasTariffRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<GasTariff> findAll() {
        return repo.findAll();
    }

    @GetMapping("/{tarifa}")
    public GasTariff findById(@PathVariable String tarifa) {
        return repo.findById(tarifa)
            .orElseThrow(() -> new ResourceNotFoundException("GasTariff not found: " + tarifa));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GasTariff create(@Valid @RequestBody GasTariff tariff) {
        if (repo.existsById(tariff.getTarifa())) {
            throw new ConflictException("GasTariff already exists: " + tariff.getTarifa());
        }
        return repo.save(tariff);
    }

    @PutMapping("/{tarifa}")
    public GasTariff update(@PathVariable String tarifa, @Valid @RequestBody GasTariff tariff) {
        if (!repo.existsById(tarifa)) {
            throw new ResourceNotFoundException("GasTariff not found: " + tarifa);
        }
        tariff.setTarifa(tarifa);
        return repo.save(tariff);
    }

    @DeleteMapping("/{tarifa}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String tarifa) {
        if (!repo.existsById(tarifa)) {
            throw new ResourceNotFoundException("GasTariff not found: " + tarifa);
        }
        repo.deleteById(tarifa);
    }
}
