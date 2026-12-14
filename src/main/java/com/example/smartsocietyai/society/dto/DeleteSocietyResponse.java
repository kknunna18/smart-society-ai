package com.example.smartsocietyai.society.dto;

import com.example.smartsocietyai.common.response.AbstractResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DeleteSocietyResponse extends AbstractResponse {
    private Long societyId;
}
