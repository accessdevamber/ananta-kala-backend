package com.anantakala.backend.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class PasswordHashDemo {

    public static void main(String[] args) {

        PasswordEncoder encoder = new BCryptPasswordEncoder();

        String aaravHash = encoder.encode("Customer@123");
        String meeraHash = encoder.encode("Customer@123");
        String rohanHash = encoder.encode("Admin@123");

        System.out.println("Aarav hash: " + aaravHash);
        System.out.println("Meera hash: " + meeraHash);
        System.out.println("Rohan hash: " + rohanHash);

        System.out.println("Aarav password matches: " + encoder.matches("Customer@123", aaravHash));

        System.out.println("Meera password matches: " + encoder.matches("Customer@123", meeraHash));

        System.out.println("Rohan password matches: " + encoder.matches("Admin@123", rohanHash));

        System.out.println("Aarav and Meera hashes equal: " + aaravHash.equals(meeraHash));
    }
}