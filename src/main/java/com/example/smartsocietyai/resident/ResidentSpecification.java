package com.example.smartsocietyai.resident;

import com.example.smartsocietyai.resident.entity.Resident;
import org.springframework.data.jpa.domain.Specification;

public class ResidentSpecification {
    private ResidentSpecification() {
    }

    public static Specification<Resident> hasFirstName(final String firstName) {

        return ((root, query, criteriaBuilder) -> {

            if (firstName == null || firstName.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), "%" + firstName.trim().toLowerCase() + "%");
        });
    }

    public static Specification<Resident> hasLastName(final String lastName) {

        return (((root, query, criteriaBuilder) -> {
            if (lastName == null || lastName.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("lastName")), lastName.trim().toLowerCase());
        }));
    }
    public static Specification<Resident> hasId(final Long id) {
        return (((root, query, criteriaBuilder) -> {
            if (id == null || id <= 0) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("id"), id);
        }));
    }

    public static Specification<Resident> hasEmail(final String email) {
        return (((root, query, criteriaBuilder) ->  {
            if (email == null || email.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), email);
        }));
    }
    public static Specification<Resident> hasPhoneNumber(final String phoneNumber) {
        return (((root, query, criteriaBuilder) ->  {
            if (phoneNumber == null || phoneNumber.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("phone")), phoneNumber);
        }));
    }
    public static Specification<Resident> hasApartmentId(final Long apartmentId) {
        return (((root, query, criteriaBuilder) ->  {
            if (apartmentId == null || apartmentId <= 0) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("apartment").get("id"), apartmentId);
        }));
    }
}
