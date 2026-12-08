package com.anantakala.backend.dto.order;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderContactRequest(

        @NotBlank(message = "Contact name is required")
        @Size(
                max = 150,
                message = "Contact name must not exceed 150 characters"
        )
        String name,


        @NotBlank(message = "Contact email is required")
        @Email(message = "Invalid contact email address")
        @Size(
                max = 254,
                message = "Contact email must not exceed 254 characters"
        )
        String email,


        @NotBlank(message = "Contact phone is required")
        @Size(
                max = 20,
                message = "Contact phone must not exceed 20 characters"
        )
        @Pattern(
                regexp = "^\\+91[6-9][0-9]{9}$",
                message = "Contact phone must be a valid Indian mobile number with +91 country code"
        )
        String phone

) {
}

//8. Understanding @Pattern for Indian mobile numbers
//Our regular expression is:
//regexp = "^\\+91[6-9][0-9]{9}$"
//
//
//Let's break it down.
//
//+91
//
//9
//
//810001001
//
//
//Country code + 10-digit mobile number
//Regex component	Meaning
//^	Beginning of input
//\+	Literal plus character
//91	Indian country code
//[6-9]	First mobile digit must be 6, 7, 8 or 9
//[0-9]{9}	Exactly nine additional digits
//$	End of input
//
//Why do we use double backslash in Java?
//The actual regular expression is:
//^\+91[6-9][0-9]{9}$
//
//
//However, Java string literals also use backslash as an escape character.
//
//Therefore, in Java source code, we write:
//"^\\+91[6-9][0-9]{9}$"
//
//
//Java converts \\ into a single backslash before passing the string to the regex engine.
