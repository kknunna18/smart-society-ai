package com.example.smartsocietyai.resident.dto;

import com.example.smartsocietyai.common.request.AbstractRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteResidentRequest extends AbstractRequest {
    private Long id;
}
