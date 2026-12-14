package com.example.smartsocietyai.resident;

import com.example.smartsocietyai.resident.dto.ResidentRequest;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.society.dto.SocietyRequest;
import com.example.smartsocietyai.society.entity.Society;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface ResidentMapper {

    @Mapping(target = "apartment", ignore = true)
    void toResidentEntity(ResidentRequest residentRequest, @MappingTarget Resident resident);
}
