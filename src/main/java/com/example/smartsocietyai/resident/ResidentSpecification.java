package com.example.smartsocietyai.resident;

import com.example.smartsocietyai.auth.entity.UserAccount;
import com.example.smartsocietyai.auth.entity.UserSocietyAccess;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.society.util.SocietyRoles;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ResidentSpecification {

    private ResidentSpecification() {
    }

    public static Specification<Resident> hasFirstName(String value) {
        return (root, query, cb) -> !StringUtils.hasText(value)
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("firstName")), contains(value));
    }

    public static Specification<Resident> hasLastName(String value) {
        return (root, query, cb) -> !StringUtils.hasText(value)
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("lastName")), contains(value));
    }

    public static Specification<Resident> hasId(Long id) {
        return (root, query, cb) -> id == null || id <= 0
                ? cb.conjunction() : cb.equal(root.get("id"), id);
    }

    public static Specification<Resident> hasEmail(String value) {
        return (root, query, cb) -> !StringUtils.hasText(value)
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("email")), contains(value));
    }

    public static Specification<Resident> hasPhoneNumber(String value) {
        return (root, query, cb) -> !StringUtils.hasText(value)
                ? cb.conjunction()
                : cb.like(root.get("phone"), "%" + value.trim() + "%");
    }

    public static Specification<Resident> hasApartmentId(Long apartmentId) {
        return (root, query, cb) -> apartmentId == null || apartmentId <= 0
                ? cb.conjunction()
                : cb.equal(root.get("apartment").get("id"), apartmentId);
    }

    /**
     * Managers see active residents in societies they manage.
     * Residents see only their own linked resident records.
     */
    public static Specification<Resident> accessibleToUser(Long userId) {
        return (root, query, cb) -> {
            if (userId == null) {
                return cb.disjunction();
            }

            Subquery<Long> managementAccess = query.subquery(Long.class);
            Root<UserSocietyAccess> manager = managementAccess.from(UserSocietyAccess.class);
            managementAccess.select(manager.get("id"));
            managementAccess.where(
                    cb.equal(manager.get("user").get("id"), userId),
                    cb.equal(manager.get("society").get("id"),
                            root.get("apartment").get("society").get("id")),
                    cb.isTrue(manager.get("active")),
                    manager.get("role").in(SocietyRoles.MANAGEMENT),
                    cb.isTrue(manager.get("society").get("active"))
            );

            Subquery<Long> residentAccess = query.subquery(Long.class);
            Root<UserSocietyAccess> residentMembership = residentAccess.from(UserSocietyAccess.class);
            residentAccess.select(residentMembership.get("id"));
            residentAccess.where(
                    cb.equal(residentMembership.get("user").get("id"), userId),
                    cb.equal(residentMembership.get("society").get("id"),
                            root.get("apartment").get("society").get("id")),
                    cb.isTrue(residentMembership.get("active")),
                    cb.equal(residentMembership.get("role"), SocietyRoles.RESIDENT),
                    cb.isTrue(residentMembership.get("society").get("active"))
            );

            Predicate activeRecords = cb.and(
                    cb.isTrue(root.get("active")),
                    cb.isTrue(root.get("apartment").get("active")),
                    cb.isTrue(root.get("apartment").get("society").get("active"))
            );
            Join<Resident, UserAccount> residentUser =
                    root.join("user", JoinType.LEFT);

            Predicate ownResident = cb.and(
                    cb.equal(residentUser.get("id"), userId),
                    cb.isTrue(residentUser.get("active")),
                    cb.exists(residentAccess)
            );

            return cb.and(activeRecords,
                    cb.or(cb.exists(managementAccess), ownResident));
        };
    }

    private static String contains(String value) {
        return "%" + value.trim().toLowerCase(java.util.Locale.ROOT) + "%";
    }
}
