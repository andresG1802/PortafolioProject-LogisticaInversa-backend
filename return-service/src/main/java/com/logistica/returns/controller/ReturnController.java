package com.logistica.returns.controller;

import com.logistica.returns.dto.CreateReturnRequest;
import com.logistica.returns.dto.ReturnResponse;
import com.logistica.returns.dto.StatusUpdateRequest;
import com.logistica.returns.model.enums.ReturnStatus;
import com.logistica.returns.service.ReturnService;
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
@RequestMapping("/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    public ResponseEntity<ReturnResponse> createReturn(@Valid @RequestBody CreateReturnRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(returnService.createReturn(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReturnResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(returnService.getReturnById(id));
    }

    @GetMapping("/number/{returnNumber}")
    public ResponseEntity<ReturnResponse> getByNumber(@PathVariable String returnNumber) {
        return ResponseEntity.ok(returnService.getReturnByNumber(returnNumber));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Page<ReturnResponse>> getByCustomer(
            @PathVariable String customerId,
            @RequestParam(required = false) ReturnStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(returnService.getReturnsByCustomer(customerId, status, pageable));
    }

    @GetMapping
    public ResponseEntity<Page<ReturnResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(returnService.getAllReturns(pageable));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ReturnResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(returnService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ReturnResponse> cancelReturn(
            @PathVariable UUID id,
            @RequestHeader("X-User-Name") String customerEmail) {
        return ResponseEntity.ok(returnService.cancelReturn(id, customerEmail));
    }
}
