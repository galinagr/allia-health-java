package com.allia.care.patients.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CreatePatientRequest {

    @NotBlank(message = "first_name is required")
    @Size(max = 100, message = "first_name must be at most 100 characters")
    @JsonProperty("first_name")
    private String firstName;

    @NotBlank(message = "last_name is required")
    @Size(max = 100, message = "last_name must be at most 100 characters")
    @JsonProperty("last_name")
    private String lastName;

    @NotNull(message = "date_of_birth is required")
    @Past(message = "date_of_birth must be a past date")
    @JsonProperty("date_of_birth")
    private LocalDate dateOfBirth;

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }
}
