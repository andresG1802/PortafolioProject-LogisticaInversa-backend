package com.logistica.warehouse.controller;

import com.logistica.warehouse.dto.InspectionRequest;
import com.logistica.warehouse.dto.ReceiveReturnRequest;
import com.logistica.warehouse.dto.WarehouseReturnResponse;
import com.logistica.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/warehouse")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @PostMapping("/receive")
    public ResponseEntity<WarehouseReturnResponse> receiveReturn(
            @Valid @RequestBody ReceiveReturnRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(warehouseService.receiveReturn(request));
    }

    @PatchMapping("/{id}/inspect")
    public ResponseEntity<WarehouseReturnResponse> inspectReturn(
            @PathVariable UUID id,
            @Valid @RequestBody InspectionRequest request) {
        return ResponseEntity.ok(warehouseService.inspectReturn(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WarehouseReturnResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(warehouseService.getById(id));
    }

    @GetMapping("/return/{returnId}")
    public ResponseEntity<WarehouseReturnResponse> getByReturnId(@PathVariable String returnId) {
        return ResponseEntity.ok(warehouseService.getByReturnId(returnId));
    }

    @GetMapping
    public ResponseEntity<Page<WarehouseReturnResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("receivedAt").descending());
        return ResponseEntity.ok(warehouseService.getAll(pageable));
    }
}
