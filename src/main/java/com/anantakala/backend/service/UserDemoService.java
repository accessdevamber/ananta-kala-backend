package com.anantakala.backend.service;

import com.anantakala.backend.entity.Role;
import com.anantakala.backend.entity.User;
import com.anantakala.backend.entity.UserAddress;
import com.anantakala.backend.enums.RoleName;
import com.anantakala.backend.repository.RoleRepository;
import com.anantakala.backend.repository.UserAddressRepository;
import com.anantakala.backend.repository.UserRepository;
import com.anantakala.backend.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class UserDemoService {

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final UserAddressRepository userAddressRepository;

    private final CurrentUserProvider currentUserProvider;

    @Transactional
    public void createCurrentUserDemoAddress() {

        UUID userId = currentUserProvider
                .getCurrentUserId()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authentication is required"
                ));

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (!user.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User is inactive"
            );
        }

        if (userAddressRepository.existsByUser_Id(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User already has saved addresses"
            );
        }

        UserAddress address = buildAddress(
                user,
                "Rajesh Sharma",
                "+919810001005",
                "House 25, Green Valley",
                "Near Hanuman Temple",
                "Pune",
                "Maharashtra",
                "411001",
                "Parents",
                true
        );

        UserAddress savedAddress =
                userAddressRepository.saveAndFlush(address);

        log.info(
                "Demo address created. Address ID: {}, User ID: {}, Label: {}, Default: {}",
                savedAddress.getId(),
                userId,
                savedAddress.getLabel(),
                savedAddress.isDefaultAddress()
        );
    }


    @Transactional
    public void createDemoUsers() {

        // Fetch existing CUSTOMER role

        Role customerRole = roleRepository
                .findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException(
                        "CUSTOMER role not found"
                ));


        // Fetch existing ADMIN role

        Role adminRole = roleRepository
                .findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "ADMIN role not found"
                ));


        // User 1

        User aarav = new User();

        aarav.setFirstName("Aarav");
        aarav.setLastName("Sharma");
        aarav.setEmail("demo.aarav@example.com");
        aarav.setPhone("+919810001001");
        aarav.setPasswordHash("DEMO_NOT_A_VALID_HASH");
        aarav.setActive(false);

        aarav.addRole(customerRole);

        userRepository.save(aarav);


        // User 2

        User meera = new User();

        meera.setFirstName("Meera");
        meera.setLastName("Iyer");
        meera.setEmail("demo.meera@example.com");
        meera.setPhone("+919810001002");
        meera.setPasswordHash("DEMO_NOT_A_VALID_HASH");
        meera.setActive(false);

        meera.addRole(customerRole);

        userRepository.save(meera);


        // User 3

        User rohan = new User();

        rohan.setFirstName("Rohan");
        rohan.setLastName("Verma");
        rohan.setEmail("demo.rohan@example.com");
        rohan.setPhone("+919810001003");
        rohan.setPasswordHash("DEMO_NOT_A_VALID_HASH");
        rohan.setActive(false);

        rohan.addRole(customerRole);
        rohan.addRole(adminRole);

        userRepository.save(rohan);


        userRepository.flush();


        log.info("Aarav User ID: {}", aarav.getId());

        log.info("Meera User ID: {}", meera.getId());

        log.info("Rohan User ID: {}", rohan.getId());

        log.info("Demo Users created successfully");
    }

    @Transactional
    public void addRole(String email, RoleName roleName) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));

        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Role not found: " + roleName
                ));

        log.info("Roles before adding: {}",
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList());

        user.addRole(role);

        userRepository.flush();

        log.info("Roles after adding: {}",
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList());
    }

    @Transactional
    public void removeRole(String email, RoleName roleName) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));

        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Role not found: " + roleName
                ));

        log.info("Roles before removing: {}",
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList());

        user.removeRole(role);

        userRepository.flush();

        log.info("Roles after removing: {}",
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList());
    }

    @Transactional(readOnly = true)
    public void testEmailQueries(String email) {

        log.info("Input email: {}", email);

        boolean exists =
                userRepository.existsByEmailIgnoreCase(email);

        log.info("User exists: {}", exists);

        userRepository.findByEmailIgnoreCase(email)
                .ifPresentOrElse(
                        user -> {
                            log.info("User ID: {}", user.getId());
                            log.info("First name: {}", user.getFirstName());
                            log.info("Stored email: {}", user.getEmail());
                        },
                        () -> log.info("User not found")
                );
    }

    @Transactional
    public void createDemoAddresses() {

        User aarav = userRepository
                .findByEmailIgnoreCase("demo.aarav@example.com")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demo user Aarav not found"
                ));

        User meera = userRepository
                .findByEmailIgnoreCase("demo.meera@example.com")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demo user Meera not found"
                ));


        // Prevent accidentally creating duplicate demo addresses

        if (userAddressRepository.existsByUser_Id(aarav.getId())
                || userAddressRepository.existsByUser_Id(meera.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Demo addresses already exist"
            );
        }


        // Aarav - Home

        UserAddress aaravHome = buildAddress(
                aarav,
                "Aarav Sharma",
                "+919810001001",
                "Flat 501, Lake View Apartments",
                "Near Main Road",
                "Bengaluru",
                "Karnataka",
                "560001",
                "Home",
                true
        );


        // Aarav - Office

        UserAddress aaravOffice = buildAddress(
                aarav,
                "Aarav Sharma",
                "+919810001001",
                "Tower 2, Tech Park",
                "Electronic City",
                "Bengaluru",
                "Karnataka",
                "560100",
                "Office",
                false
        );


        // Aarav - Parents

        UserAddress aaravParents = buildAddress(
                aarav,
                "Rajesh Sharma",
                "+919810001005",
                "House 25, Green Valley",
                null,
                "Pune",
                "Maharashtra",
                "411001",
                "Parents",
                false
        );


        // Meera - Home

        UserAddress meeraHome = buildAddress(
                meera,
                "Meera Iyer",
                "+919810001002",
                "Flat 302, Ocean View Apartments",
                null,
                "Mumbai",
                "Maharashtra",
                "400001",
                "Home",
                true
        );


        // Meera - Office

        UserAddress meeraOffice = buildAddress(
                meera,
                "Meera Iyer",
                "+919810001002",
                "Building 4, Business Park",
                "Andheri East",
                "Mumbai",
                "Maharashtra",
                "400069",
                "Office",
                false
        );


        List<UserAddress> addresses =
                userAddressRepository.saveAllAndFlush(
                        List.of(
                                aaravHome,
                                aaravOffice,
                                aaravParents,
                                meeraHome,
                                meeraOffice
                        )
                );


        addresses.forEach(address -> log.info(
                "Address ID: {}, User ID: {}, Label: {}, Default: {}",
                address.getId(),
                address.getUser().getId(),
                address.getLabel(),
                address.isDefaultAddress()
        ));
    }

    @Transactional(readOnly = true)
    public void getDemoAddresses(String email) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        List<UserAddress> addresses = userAddressRepository
                .findByUser_IdOrderByDefaultAddressDescCreatedAtDescIdDesc(
                        user.getId()
                );


        log.info("User ID: {}", user.getId());
        log.info("User email: {}", user.getEmail());
        log.info("Total addresses: {}", addresses.size());


        if (addresses.isEmpty()) {

            log.info("No saved addresses found");

            return;
        }


        for (UserAddress address : addresses) {

            log.info(
                    "Address ID: {}, Label: {}, City: {}, " +
                            "Default: {}, Created At: {}",
                    address.getId(),
                    address.getLabel(),
                    address.getCity(),
                    address.isDefaultAddress(),
                    address.getCreatedAt()
            );
        }
    }

    @Transactional(readOnly = true)
    public void getDemoAddressById(
            String email,
            UUID addressId
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        log.info("Requesting User ID: {}", user.getId());
        log.info("Requesting User Email: {}", user.getEmail());
        log.info("Requested Address ID: {}", addressId);


        UserAddress address = userAddressRepository
                .findByIdAndUser_Id(addressId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Address not found"
                ));


        log.info("Address found successfully");

        log.info(
                "Address ID: {}, Owner ID: {}, Label: {}, " +
                        "City: {}, Default: {}",
                address.getId(),
                address.getUser().getId(),
                address.getLabel(),
                address.getCity(),
                address.isDefaultAddress()
        );
    }

    @Transactional(readOnly = true)
    public void getDemoDefaultAddress(String email) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));

        UUID userId = user.getId();

        log.info("User ID: {}", userId);
        log.info("User Email: {}", user.getEmail());


        // Check whether the user has any saved address

        boolean hasAddresses = userAddressRepository.existsByUser_Id(userId);

        log.info("Has saved addresses: {}", hasAddresses);


        // Count saved addresses

        long addressCount = userAddressRepository.countByUser_Id(userId);

        log.info("Total saved addresses: {}", addressCount);


        // Retrieve default address

        Optional<UserAddress> defaultAddress =
                userAddressRepository
                        .findByUser_IdAndDefaultAddressTrue(userId);


        defaultAddress.ifPresentOrElse(

                address -> log.info(
                        "Default Address ID: {}, Label: {}, City: {}, " +
                                "Default: {}",
                        address.getId(),
                        address.getLabel(),
                        address.getCity(),
                        address.isDefaultAddress()
                ),

                () -> log.info("No default address found")
        );
    }

    @Transactional
    public void testDuplicateDefaultAddress(
            String email,
            UUID addressId
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        UserAddress address = userAddressRepository
                .findByIdAndUser_Id(addressId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Address not found"
                ));


        log.info(
                "Address ID: {}, Label: {}, Current Default: {}",
                address.getId(),
                address.getLabel(),
                address.isDefaultAddress()
        );


        // Deliberately set another address as default
        // without removing the existing default

        address.setDefaultAddress(true);


        log.info("Attempting to flush address changes");


        userAddressRepository.flush();


        log.info("Address updated successfully");
    }

    @Transactional
    public void switchDefaultAddress(
            String email,
            UUID addressId
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        // Retrieve the requested address with ownership validation

        UserAddress newDefaultAddress = userAddressRepository
                .findByIdAndUser_Id(addressId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Address not found"
                ));


        // If the requested address is already default,
        // no update is required

        if (newDefaultAddress.isDefaultAddress()) {

            log.info(
                    "Address {} is already the default address",
                    addressId
            );

            return;
        }


        // Retrieve the current default address

        Optional<UserAddress> currentDefaultAddress =
                userAddressRepository
                        .findByUser_IdAndDefaultAddressTrue(
                                user.getId()
                        );


        // Step 1: Remove the existing default

        if (currentDefaultAddress.isPresent()) {

            UserAddress oldDefaultAddress =
                    currentDefaultAddress.get();

            oldDefaultAddress.setDefaultAddress(false);

            userAddressRepository.flush();

            log.info(
                    "Previous default removed: {}",
                    oldDefaultAddress.getLabel()
            );
        }


        // Step 2: Assign the new default

        newDefaultAddress.setDefaultAddress(true);

        userAddressRepository.flush();


        log.info(
                "New default address assigned: {}, Address ID: {}",
                newDefaultAddress.getLabel(),
                newDefaultAddress.getId()
        );
    }

    @Transactional
    public void updateDemoAddress(
            String email,
            UUID addressId,
            String label,
            String addressLine1
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        UserAddress address = userAddressRepository
                .findByIdAndUser_Id(addressId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Address not found"
                ));


        if (label == null || label.isBlank()
                || label.length() > 50) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid address label"
            );
        }


        if (addressLine1 == null || addressLine1.isBlank()
                || addressLine1.length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid address line"
            );
        }


        log.info(
                "Before update - Label: {}, Address: {}",
                address.getLabel(),
                address.getAddressLine1()
        );


        address.setLabel(label.trim());
        address.setAddressLine1(addressLine1.trim());


        userAddressRepository.flush();


        log.info(
                "After update - Label: {}, Address: {}, Updated At: {}",
                address.getLabel(),
                address.getAddressLine1(),
                address.getUpdatedAt()
        );
    }

    @Transactional
    public void deleteDemoAddress(
            String email,
            UUID addressId
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found: " + email
                ));


        UserAddress address = userAddressRepository
                .findByIdAndUser_Id(addressId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Address not found"
                ));


        boolean wasDefault = address.isDefaultAddress();

        String deletedLabel = address.getLabel();


        // Step 1: Delete the requested address

        userAddressRepository.delete(address);

        userAddressRepository.flush();


        log.info(
                "Address deleted: {}, Was default: {}",
                deletedLabel,
                wasDefault
        );


        // Step 2: Assign a replacement if required

        if (wasDefault) {

            List<UserAddress> remainingAddresses =
                    userAddressRepository
                            .findByUser_IdOrderByDefaultAddressDescCreatedAtDescIdDesc(
                                    user.getId()
                            );


            if (!remainingAddresses.isEmpty()) {

                UserAddress newDefaultAddress =
                        remainingAddresses.get(0);


                newDefaultAddress.setDefaultAddress(true);

                userAddressRepository.flush();


                log.info(
                        "Replacement default address: {}",
                        newDefaultAddress.getLabel()
                );

            } else {

                log.info("User has no remaining saved addresses");
            }
        }
    }

    private UserAddress buildAddress(
            User user,
            String recipientName,
            String recipientPhone,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String postalCode,
            String label,
            boolean defaultAddress
    ) {

        UserAddress address = new UserAddress();

        address.setUser(user);

        address.setRecipientName(recipientName);
        address.setRecipientPhone(recipientPhone);

        address.setAddressLine1(addressLine1);
        address.setAddressLine2(addressLine2);

        address.setCity(city);
        address.setState(state);
        address.setPostalCode(postalCode);
        address.setCountry("IN");

        address.setLabel(label);
        address.setDefaultAddress(defaultAddress);

        return address;
    }
}
