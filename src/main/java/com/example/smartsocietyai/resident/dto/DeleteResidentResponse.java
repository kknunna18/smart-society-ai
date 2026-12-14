package com.example.smartsocietyai.resident.dto;

import com.example.smartsocietyai.common.response.AbstractResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteResidentResponse extends AbstractResponse {
    private Long residentId;
}
