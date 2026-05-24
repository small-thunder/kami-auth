package com.kami.auth.modules.product.controller;

import com.kami.auth.aspect.AuditLog;
import com.kami.auth.common.PageResult;
import com.kami.auth.common.Result;
import com.kami.auth.modules.product.dto.ProductCreateRequest;
import com.kami.auth.modules.product.dto.ProductUpdateRequest;
import com.kami.auth.modules.product.dto.ProductVO;
import com.kami.auth.modules.product.service.ProductService;
import com.kami.auth.security.SecurityUtils;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台-产品")
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    @GetMapping
    public Result<PageResult<ProductVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Byte status) {
        return Result.ok(PageResult.from(service.page(page, size, keyword, status)));
    }

    @GetMapping("/{id}")
    public Result<ProductVO> get(@PathVariable Long id) {
        return Result.ok(service.get(id));
    }

    @PostMapping
    @AuditLog(value = "product.create", targetType = "product")
    public Result<ProductVO> create(@Valid @RequestBody ProductCreateRequest req) {
        return Result.ok(service.create(req, SecurityUtils.currentAdminId()));
    }

    @PutMapping("/{id}")
    @AuditLog(value = "product.update", targetType = "product", targetIdExpr = "#id")
    public Result<ProductVO> update(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest req) {
        return Result.ok(service.update(id, req));
    }

    @PostMapping("/{id}/rotate-keys")
    @AuditLog(value = "product.rotateKeys", targetType = "product", targetIdExpr = "#id")
    public Result<ProductVO> rotateKeys(@PathVariable Long id) {
        return Result.ok(service.rotateKeys(id));
    }

    @DeleteMapping("/{id}")
    @AuditLog(value = "product.delete", targetType = "product", targetIdExpr = "#id")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.ok();
    }
}
