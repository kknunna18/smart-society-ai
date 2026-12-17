package com.example.smartsocietyai.society;

import com.example.smartsocietyai.society.dto.SocietyRequest;
import com.example.smartsocietyai.society.dto.SocietyResponse;
import com.example.smartsocietyai.society.entity.Society;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface SocietyMapper {

    SocietyResponse toSocietyResponse(Society society);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "apartments", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void toSocietyEntity(SocietyRequest societyRequest, @MappingTarget Society society);
}
