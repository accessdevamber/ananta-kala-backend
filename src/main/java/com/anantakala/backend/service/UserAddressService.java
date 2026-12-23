package com.anantakala.backend.service;

import com.anantakala.backend.dto.useraddress.UserAddressRequest;
import com.anantakala.backend.dto.useraddress.UserAddressResponse;
import com.anantakala.backend.entity.User;
import com.anantakala.backend.entity.UserAddress;
import com.anantakala.backend.mapper.UserAddressMapper;
import com.anantakala.backend.repository.UserAddressRepository;
import com.anantakala.backend.repository.UserRepository;
import com.anantakala.backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserAddressService {

    private final UserAddressRepository userAddressRepository;

    private final UserRepository userRepository;

    private final CurrentUserProvider currentUserProvider;

    private final UserAddressMapper userAddressMapper;


    // 1. Create address

    @Transactional
    public UserAddressResponse createAddress(
            UserAddressRequest request
    ) {

        UUID userId = getCurrentUserId();

        User user = getActiveUserForUpdate(userId);

        boolean firstAddress =
                !userAddressRepository.existsByUser_Id(userId);

        UserAddress address = new UserAddress();

        userAddressMapper.updateEntity(request, address);

        address.setUser(user);

        address.setDefaultAddress(firstAddress);

        UserAddress savedAddress = userAddressRepository.saveAndFlush(address);

        log.info(
                "Address created. Address ID: {}, User ID: {}, Default: {}",
                savedAddress.getId(),
                userId,
                savedAddress.isDefaultAddress()
        );

        return userAddressMapper.toResponse(savedAddress);
    }


    // 2. Get all addresses of logged-in user

    @Transactional(readOnly = true)
    public List<UserAddressResponse> getMyAddresses() {

        UUID userId = getCurrentUserId();

        getActiveUser(userId);

        List<UserAddress> addresses =
                userAddressRepository
                        .findByUser_IdOrderByDefaultAddressDescCreatedAtDescIdDesc(
                                userId
                        );

        log.info(
                "Addresses fetched. User ID: {}, Count: {}",
                userId,
                addresses.size()
        );

        return addresses.stream()
                .map(userAddressMapper::toResponse)
                .toList();
    }


    // 3. Get address by ID

    @Transactional(readOnly = true)
    public UserAddressResponse getAddressById(UUID addressId) {

        UUID userId = getCurrentUserId();

        getActiveUser(userId);

        UserAddress address = findOwnedAddress(addressId, userId);

        return userAddressMapper.toResponse(address);
    }


    // 4. Get default address

    @Transactional(readOnly = true)
    public UserAddressResponse getDefaultAddress() {

        UUID userId = getCurrentUserId();

        getActiveUser(userId);

        UserAddress address = userAddressRepository
                .findByUser_IdAndDefaultAddressTrue(userId)
                .orElseThrow(() -> {
                    log.warn("Default address not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Default address not found"
                    );
                });

        return userAddressMapper.toResponse(address);
    }


    // 5. Update address

    @Transactional
    public UserAddressResponse updateAddress(
            UUID addressId,
            UserAddressRequest request
    ) {

        UUID userId = getCurrentUserId();

        getActiveUserForUpdate(userId);

        UserAddress address = findOwnedAddress(addressId, userId);

        userAddressMapper.updateEntity(request, address);

        userAddressRepository.flush();

        log.info(
                "Address updated. Address ID: {}, User ID: {}",
                addressId,
                userId
        );

        return userAddressMapper.toResponse(address);
    }


    // 6. Switch default address

    @Transactional
    public UserAddressResponse setDefaultAddress(
            UUID addressId
    ) {

        UUID userId = getCurrentUserId();

        getActiveUserForUpdate(userId);

        UserAddress newDefaultAddress = findOwnedAddress(addressId, userId);

        // Already default - no update required

        if (newDefaultAddress.isDefaultAddress()) {
            log.warn("Already default address. No change needed");
            return userAddressMapper.toResponse(
                    newDefaultAddress
            );
        }

        // Remove previous default

        userAddressRepository
                .findByUser_IdAndDefaultAddressTrue(userId)
                .ifPresent(oldDefaultAddress -> {

                    oldDefaultAddress.setDefaultAddress(false);

                    userAddressRepository.flush();
                });

        // Assign new default

        newDefaultAddress.setDefaultAddress(true);

        userAddressRepository.flush();

        log.info(
                "Default address changed. Address ID: {}, User ID: {}",
                addressId,
                userId
        );

        return userAddressMapper.toResponse(
                newDefaultAddress
        );
    }


    // 7. Delete address

    @Transactional
    public void deleteAddress(UUID addressId) {

        UUID userId = getCurrentUserId();

        getActiveUserForUpdate(userId);

        UserAddress address = findOwnedAddress(addressId, userId);

        boolean wasDefault = address.isDefaultAddress();

        userAddressRepository.delete(address);

        userAddressRepository.flush();

        // If deleted address was default,
        // assign a replacement if available

        if (wasDefault) {

            log.info("Deleted the default address");
            List<UserAddress> remainingAddresses =
                    userAddressRepository
                            .findByUser_IdOrderByDefaultAddressDescCreatedAtDescIdDesc(
                                    userId
                            );

            if (!remainingAddresses.isEmpty()) {

                UserAddress replacement = remainingAddresses.get(0);

                replacement.setDefaultAddress(true);

                userAddressRepository.flush();

                log.info("Replacement default address: {}", replacement.getId());
            }
        }

        log.info(
                "Address deleted. Address ID: {}, User ID: {}",
                addressId,
                userId
        );
    }


    // ================= PRIVATE METHODS =================


    private UUID getCurrentUserId() {

        return currentUserProvider
                .getCurrentUserId()
                .orElseThrow(() -> {
                    log.warn("Authentication is required");
                    return new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Authentication is required"
                    );
                });
    }


    private User getActiveUser(UUID userId) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> {
                    log.warn("User not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found"
                    );
                });

        validateActiveUser(user);

        return user;
    }


    private User getActiveUserForUpdate(UUID userId) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() -> {
                    log.warn("User not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found"
                    );
                });

        validateActiveUser(user);

        return user;
    }


    private void validateActiveUser(User user) {

        if (!user.isActive()) {
            log.warn("User is inactive");
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User is inactive"
            );
        }
    }


    private UserAddress findOwnedAddress(
            UUID addressId,
            UUID userId
    ) {

        return userAddressRepository
                .findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() -> {
                    log.warn("Address not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Address not found"
                    );
                });
    }
}