package com.example.smartsocietyai.resident.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResidentDto {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Long apartmentId;
}
