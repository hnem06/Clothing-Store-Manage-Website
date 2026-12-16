package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.entity.Address;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.repository.AddressRepository;
import com.cuahang.quanao.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Addresses", description = "Quản lý địa chỉ giao hàng")
@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressRepository addressRepository;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressDto>>> getMyAddresses() {
        User user = authService.getCurrentUser();
        List<Address> addresses = addressRepository.findByUserId(user.getId());
        return ResponseEntity.ok(ApiResponse.success(addresses.stream().map(this::toDto).toList()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressDto>> createAddress(@RequestBody Map<String, String> body) {
        User user = authService.getCurrentUser();
        boolean isFirst = addressRepository.findByUserId(user.getId()).isEmpty();
        for (String field : List.of("receiverName", "phone", "province", "district", "ward", "streetAddress")) {
            String value = body.get(field);
            if (value == null || value.isBlank()) {
                throw new BadRequestException("Vui lòng nhập đầy đủ thông tin địa chỉ (" + field + ")");
            }
        }
        Address address = Address.builder()
            .user(user)
            .receiverName(body.get("receiverName"))
            .phone(body.get("phone"))
            .province(body.get("province"))
            .district(body.get("district"))
            .ward(body.get("ward"))
            .streetAddress(body.get("streetAddress"))
            .isDefault(isFirst) // Địa chỉ đầu tiên = mặc định
            .build();
        address = addressRepository.save(address);
        return ResponseEntity.ok(ApiResponse.success("Thêm địa chỉ thành công", toDto(address)));
    }

    @PatchMapping("/{id}/set-default")
    public ResponseEntity<ApiResponse<Void>> setDefault(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        List<Address> addresses = addressRepository.findByUserId(user.getId());
        addresses.forEach(a -> {
            a.setIsDefault(a.getId().equals(id));
            addressRepository.save(a);
        });
        return ResponseEntity.ok(ApiResponse.success("Đã đặt làm mặc định", null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        Address address = addressRepository.findById(id)
            .filter(a -> a.getUser().getId().equals(user.getId()))   // chỉ xóa địa chỉ của chính mình
            .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ", id));
        addressRepository.delete(address);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa địa chỉ", null));
    }

    private AddressDto toDto(Address a) {
        String full = a.getStreetAddress() + ", " + a.getWard() + ", " + a.getDistrict() + ", " + a.getProvince();
        return new AddressDto(a.getId(), a.getReceiverName(), a.getPhone(),
            a.getProvince(), a.getDistrict(), a.getWard(), a.getStreetAddress(), full, a.getIsDefault());
    }

    public record AddressDto(Long id, String receiverName, String phone,
        String province, String district, String ward, String streetAddress,
        String fullAddress, Boolean isDefault) {}
}
