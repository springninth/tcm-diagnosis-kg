package org.blsys.zyzstp.controller;

import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.ApiResponse;
import org.blsys.zyzstp.model.DictItem;
import org.blsys.zyzstp.model.DictType;
import org.blsys.zyzstp.service.DictService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dict")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DictController {

    private final DictService dictService;

    @GetMapping("/types")
    public ApiResponse<List<DictType>> getAllTypes() {
        return ApiResponse.success(dictService.getAllTypes());
    }

    @PostMapping("/types")
    public ApiResponse<Void> addType(@RequestBody DictType type) {
        dictService.addType(type);
        return ApiResponse.success(null);
    }

    @PutMapping("/types/{id}")
    public ApiResponse<Void> updateType(@PathVariable Long id, @RequestBody DictType type) {
        type.setId(id);
        dictService.updateType(type);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/types/{id}")
    public ApiResponse<Void> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/items/{typeCode}")
    public ApiResponse<List<DictItem>> getItemsByType(@PathVariable String typeCode) {
        return ApiResponse.success(dictService.getItemsByType(typeCode));
    }

    @PostMapping("/items")
    public ApiResponse<Void> addItem(@RequestBody DictItem item) {
        dictService.addItem(item);
        return ApiResponse.success(null);
    }

    @PutMapping("/items/{id}")
    public ApiResponse<Void> updateItem(@PathVariable Long id, @RequestBody DictItem item) {
        item.setId(id);
        dictService.updateItem(item);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable Long id) {
        dictService.deleteItem(id);
        return ApiResponse.success(null);
    }
}
