package com.example.smartsocietyai.society.entity;

import com.example.smartsocietyai.apartment.entity.Apartment;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "societies")
@AllArgsConstructor

public class Society {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String address;

    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "society")
    private List<Apartment> apartments = new ArrayList<>();

    @Setter(AccessLevel.NONE)
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Setter(AccessLevel.NONE)
    private LocalDateTime updatedAt;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean active = true;


    private LocalDateTime deletedAt;

    public Society() {
    }

    public Society(String code, String name, String address) {
        this.code = code;
        this.name = name;
        this.address = address;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

}
