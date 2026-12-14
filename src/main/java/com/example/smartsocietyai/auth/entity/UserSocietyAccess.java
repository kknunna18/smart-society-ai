package com.example.smartsocietyai.auth.entity;

import com.example.smartsocietyai.society.entity.Society;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "user_society_access",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "society_id"}
        )
)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserSocietyAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "society_id", nullable = false)
    private Society society;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private Boolean active = true;
}
