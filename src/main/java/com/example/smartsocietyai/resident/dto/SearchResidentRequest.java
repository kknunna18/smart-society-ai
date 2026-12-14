package com.example.smartsocietyai.resident.dto;

import com.example.smartsocietyai.common.request.AbstractRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchResidentRequest extends AbstractRequest {
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Long id;
    private Long apartmentId;
    private Integer pageNo;
    private Integer pageSize;
    private String sortBy;
    private String sortOrder;
}
