package com.example.smartsocietyai.apartment.entity;

import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.society.entity.Society;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@Table(
        name = "apartments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_apartment_society_number",
                columnNames = {"society_id", "apartment_number"}
        )
)
public class Apartment {

    @Setter(AccessLevel.NONE)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "apartment_number", nullable = false, length = 30)
    private String apartmentNumber;

    private Integer floorNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "society_id", nullable = false)
    private Society society;

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "apartment")
    private List<Resident> residents = new ArrayList<>();

    @Setter(AccessLevel.NONE)
    private LocalDateTime updatedAt;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean active = true;

    private LocalDateTime deletedAt;


    protected Apartment() {
    }

    public Apartment(String apartmentNumber, Integer floorNumber, Society society) {
        this.apartmentNumber = apartmentNumber;
        this.floorNumber = floorNumber;
        this.society = society;
    }

}
