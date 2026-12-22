package com.anantakala.backend.controller;

import com.anantakala.backend.dto.useraddress.UserAddressRequest;
import com.anantakala.backend.dto.useraddress.UserAddressResponse;
import com.anantakala.backend.service.UserAddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/user-addresses")
@RequiredArgsConstructor
public class UserAddressController {

    private final UserAddressService userAddressService;

    // 1. Create address

    @PostMapping
    public ResponseEntity<UserAddressResponse> createAddress(
            @Valid @RequestBody UserAddressRequest request
    ) {

        UserAddressResponse response = userAddressService.createAddress(request);

        URI location = URI.create(
                "/api/user-addresses/" + response.id()
        );

        return ResponseEntity
                .created(location)
                .body(response);
    }

    // 2. Get my addresses

    @GetMapping
    public ResponseEntity<List<UserAddressResponse>> getMyAddresses() {

        return ResponseEntity.ok(
                userAddressService.getMyAddresses()
        );
    }

    // 3. Get address by ID

    @GetMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> getAddressById(
            @PathVariable UUID addressId
    ) {

        return ResponseEntity.ok(
                userAddressService.getAddressById(addressId)
        );
    }

    // 4. Get default address

    @GetMapping("/default")
    public ResponseEntity<UserAddressResponse> getDefaultAddress() {

        return ResponseEntity.ok(
                userAddressService.getDefaultAddress()
        );
    }

    // 5. Update address

    @PutMapping("/{addressId}")
    public ResponseEntity<UserAddressResponse> updateAddress(
            @PathVariable UUID addressId,
            @Valid @RequestBody UserAddressRequest request
    ) {

        return ResponseEntity.ok(
                userAddressService.updateAddress(
                        addressId,
                        request
                )
        );
    }

    // 6. Set default address

    @PatchMapping("/{addressId}/default")
    public ResponseEntity<UserAddressResponse> setDefaultAddress(
            @PathVariable UUID addressId
    ) {

        return ResponseEntity.ok(
                userAddressService.setDefaultAddress(addressId)
        );
    }

    // 7. Delete address

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @PathVariable UUID addressId
    ) {

        userAddressService.deleteAddress(addressId);

        return ResponseEntity.noContent().build();
    }
}