package com.delivery.verify.web;

import com.delivery.verify.model.ProductPackage;
import com.delivery.verify.repo.PackageRepository;
import com.delivery.verify.security.AuthenticatedUser;
import com.delivery.verify.service.PackageService;
import com.delivery.verify.service.QrCodeService;
import com.delivery.verify.web.dto.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/packages")
public class PackageController {
    private final PackageService service;
    private final PackageRepository repo;
    private final QrCodeService qr;

    public PackageController(PackageService service, PackageRepository repo, QrCodeService qr) {
        this.service = service; this.repo = repo; this.qr = qr;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PackageResponse create(@Valid @RequestBody CreatePackageRequest r, @AuthenticationPrincipal AuthenticatedUser u) {
        return toDto(service.create(u.username(), r.productName(), r.batchNumber(), r.manufacturer(), r.quantity()));
    }

    @GetMapping
    public List<PackageResponse> mine(@AuthenticationPrincipal AuthenticatedUser u) {
        return service.listFor(u.username()).stream().map(this::toDto).toList();
    }

    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qrImage(@PathVariable String id, @AuthenticationPrincipal AuthenticatedUser u) {
        ProductPackage p = owned(id, u);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(qr.png(service.qrFor(p).encode(), 320));
    }

    /** A seller can only see their own packages; others get 404 (not 403) to avoid leaking existence. */
    private ProductPackage owned(String id, AuthenticatedUser u) {
        return repo.findById(id).filter(p -> p.getSellerUsername().equals(u.username()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found"));
    }

    private PackageResponse toDto(ProductPackage p) {
        return new PackageResponse(p.getId(), p.getProductName(), p.getBatchNumber(), p.getManufacturer(),
                p.getQuantity(), p.getCreatedAt(), p.getStatus(), service.qrFor(p).encode());
    }
}
