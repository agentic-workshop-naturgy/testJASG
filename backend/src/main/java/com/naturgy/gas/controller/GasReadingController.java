package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ConflictException;
import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.GasReading;
import com.naturgy.gas.repository.GasReadingRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/gas/readings")
public class GasReadingController {

    private final GasReadingRepository repo;

    public GasReadingController(GasReadingRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<GasReading> findAll(@RequestParam(required = false) String cups) {
        if (cups != null && !cups.isBlank()) {
            return repo.findByCupsOrderByFechaDesc(cups);
        }
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public GasReading findById(@PathVariable Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("GasReading not found: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GasReading create(@Valid @RequestBody GasReading reading) {
        if (repo.existsByCupsAndFecha(reading.getCups(), reading.getFecha())) {
            throw new ConflictException("Reading already exists for cups=" + reading.getCups()
                + " fecha=" + reading.getFecha());
        }
        return repo.save(reading);
    }

    @PutMapping("/{id}")
    public GasReading update(@PathVariable Long id, @Valid @RequestBody GasReading reading) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("GasReading not found: " + id);
        }
        reading.setId(id);
        return repo.save(reading);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("GasReading not found: " + id);
        }
        repo.deleteById(id);
    }
}
