package com.example.smartsocietyai.society.dto;

import com.example.smartsocietyai.common.request.AbstractRequest;
import com.example.smartsocietyai.common.request.Pageable;
import jakarta.persistence.EntityManager;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchSocietyRequest extends AbstractRequest {
    private String id;
    private String code;
    private String name;
    private String address;
    private String apartmentNumber;
    private Integer floorNumber;
    private Integer pageNo;
    private Integer pageSize;
    private String sortBy;
    private String sortOrder;
}
