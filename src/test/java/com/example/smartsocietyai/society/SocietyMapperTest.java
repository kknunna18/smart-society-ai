package com.example.smartsocietyai.society;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.society.dto.SocietyRequest;
import com.example.smartsocietyai.society.entity.Society;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SocietyMapperTest {

    private final SocietyMapper mapper = Mappers.getMapper(SocietyMapper.class);

    @Test
    void updatesSocietyWithoutChangingIdentityOrCreationTime() {
        Society society = new Society("old", "Old name", "Old address");
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 1, 12, 0);
        Apartment apartment = new Apartment("101", 1, society);
        society.getApartments().add(apartment);
        ReflectionTestUtils.setField(society, "id", 1L);
        ReflectionTestUtils.setField(society, "createdAt", createdAt);

        mapper.toSocietyEntity(new SocietyRequest("new", "New name", "New address", 2L), society);

        assertEquals(1L, society.getId());
        assertEquals("new", society.getCode());
        assertEquals("New name", society.getName());
        assertEquals("New address", society.getAddress());
        assertEquals(createdAt, society.getCreatedAt());
        assertEquals(1, society.getApartments().size());
        assertEquals(apartment, society.getApartments().get(0));
    }

    @Test
    void ignoresNullRequest() {
        Society society = new Society("code", "Name", "Address");

        mapper.toSocietyEntity(null, society);

        assertEquals("code", society.getCode());
        assertEquals("Name", society.getName());
        assertEquals("Address", society.getAddress());
    }
}
