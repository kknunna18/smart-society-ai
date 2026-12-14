package com.example.smartsocietyai.society.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SearchSocietyDto {
    private String societyName;
    private String societyCode;
    private Long id;
    private String address;
    private LocalDateTime createdDate;
}
