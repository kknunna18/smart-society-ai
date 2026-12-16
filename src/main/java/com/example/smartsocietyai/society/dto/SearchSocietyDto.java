package com.example.smartsocietyai.society.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchSocietyDto {
    private Long id;
    private String societyName;
    private String societyCode;
    private String address;
    private LocalDateTime createdDate;
}
