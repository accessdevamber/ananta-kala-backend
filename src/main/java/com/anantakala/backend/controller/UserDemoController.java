package com.anantakala.backend.controller;

import com.anantakala.backend.enums.RoleName;
import com.anantakala.backend.service.UserDemoService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users/demo")
@RequiredArgsConstructor
@Profile("local-demo")
public class UserDemoController {

    private final UserDemoService userDemoService;

    @PostMapping("/addresses/current-user")
    public ResponseEntity<String> createCurrentUserDemoAddress() {

        userDemoService.createCurrentUserDemoAddress();

        return ResponseEntity.ok(
                "Current User demo address created successfully"
        );
    }

    @PostMapping
    public ResponseEntity<String> createDemoUsers() {

        userDemoService.createDemoUsers();

        return ResponseEntity.ok(
                "Demo Users created successfully"
        );
    }

    @PostMapping("/roles")
    public ResponseEntity<String> addRole(
            @RequestParam String email,
            @RequestParam RoleName roleName
    ) {

        userDemoService.addRole(email, roleName);

        return ResponseEntity.ok(
                "Role assigned successfully"
        );
    }

    @DeleteMapping("/roles")
    public ResponseEntity<String> removeRole(
            @RequestParam String email,
            @RequestParam RoleName roleName
    ) {

        userDemoService.removeRole(email, roleName);

        return ResponseEntity.ok(
                "Role removed successfully"
        );
    }

    @GetMapping("/email")
    public ResponseEntity<String> testEmailQueries(
            @RequestParam String email
    ) {

        userDemoService.testEmailQueries(email);

        return ResponseEntity.ok(
                "Email queries executed. Check application logs."
        );
    }

    @PostMapping("/addresses")
    public ResponseEntity<String> createDemoAddresses() {

        userDemoService.createDemoAddresses();

        return ResponseEntity.ok(
                "Demo addresses created successfully"
        );
    }

    @GetMapping("/addresses")
    public ResponseEntity<String> getDemoAddresses(
            @RequestParam String email
    ) {

        userDemoService.getDemoAddresses(email);

        return ResponseEntity.ok(
                "Addresses retrieved. Check application logs."
        );
    }

    @GetMapping("/addresses/{addressId}")
    public ResponseEntity<String> getDemoAddressById(
            @PathVariable UUID addressId,
            @RequestParam String email
    ) {

        userDemoService.getDemoAddressById(
                email,
                addressId
        );

        return ResponseEntity.ok(
                "Address found. Check application logs."
        );
    }

    @GetMapping("/addresses/default")
    public ResponseEntity<String> getDemoDefaultAddress(
            @RequestParam String email
    ) {

        userDemoService.getDemoDefaultAddress(email);

        return ResponseEntity.ok(
                "Default address query executed. Check application logs."
        );
    }

    @PatchMapping("/addresses/{addressId}/test-default")
    public ResponseEntity<String> testDuplicateDefaultAddress(
            @PathVariable UUID addressId,
            @RequestParam String email
    ) {

        userDemoService.testDuplicateDefaultAddress(
                email,
                addressId
        );

        return ResponseEntity.ok(
                "Address updated successfully"
        );
    }

    @PatchMapping("/addresses/{addressId}/default")
    public ResponseEntity<String> switchDefaultAddress(
            @PathVariable UUID addressId,
            @RequestParam String email
    ) {

        userDemoService.switchDefaultAddress(
                email,
                addressId
        );

        return ResponseEntity.ok(
                "Default address updated successfully"
        );
    }

    @PatchMapping("/addresses/{addressId}")
    public ResponseEntity<String> updateDemoAddress(
            @PathVariable UUID addressId,
            @RequestParam String email,
            @RequestParam String label,
            @RequestParam String addressLine1
    ) {

        userDemoService.updateDemoAddress(
                email,
                addressId,
                label,
                addressLine1
        );

        return ResponseEntity.ok(
                "Address updated successfully"
        );
    }

    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<Void> deleteDemoAddress(
            @PathVariable UUID addressId,
            @RequestParam String email
    ) {

        userDemoService.deleteDemoAddress(
                email,
                addressId
        );

        return ResponseEntity.noContent().build();
    }

}
