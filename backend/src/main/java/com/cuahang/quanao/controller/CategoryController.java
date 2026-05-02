package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.CategoryResponse;
import com.cuahang.quanao.service.impl.CategoryServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@io.swagger.v3.oas.annotations.tags.Tag(name = "Categories", description = "Quản lý danh mục sản phẩm + upload ảnh")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryServiceImpl categoryService;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getAllCategories()));
    }

    @GetMapping("/flat")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getFlat() {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getFlatCategories()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getById(id)));
    }

    @PostMapping(consumes = {"multipart/form-data", "application/json"})
    public ResponseEntity<ApiResponse<CategoryResponse>> create(
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "parentId", required = false) Long parentId,
            @RequestParam(value = "image", required = false) MultipartFile image) throws IOException {
        String imageUrl = saveImage(image);
        return ResponseEntity.ok(ApiResponse.success("Tạo danh mục thành công",
                categoryService.create(name, description, parentId, imageUrl)));
    }

    @PutMapping(value = "/{id}", consumes = {"multipart/form-data", "application/json"})
    public ResponseEntity<ApiResponse<CategoryResponse>> update(
            @PathVariable Long id,
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "image", required = false) MultipartFile image) throws IOException {
        String imageUrl = saveImage(image);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thành công",
                categoryService.update(id, name, description, imageUrl)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Xóa danh mục thành công", null));
    }

    private String saveImage(MultipartFile image) throws IOException {
        if (image == null || image.isEmpty()) return null;
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
        String ext = "";
        String original = image.getOriginalFilename();
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf("."));
        }
        String fileName = "cat-" + UUID.randomUUID() + ext;
        Files.copy(image.getInputStream(), uploadPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        log.info("Uploaded category image: {}", fileName);
        return "/uploads/" + fileName;
    }
}
