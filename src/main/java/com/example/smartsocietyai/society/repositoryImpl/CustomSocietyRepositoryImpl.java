package com.example.smartsocietyai.society.repositoryImpl;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.auth.entity.UserSocietyAccess;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.society.dto.SearchSocietyDto;
import com.example.smartsocietyai.society.dto.SearchSocietyRequest;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.CustomSocietyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class CustomSocietyRepositoryImpl implements CustomSocietyRepository {

    @PersistenceContext
    private EntityManager entityManager;
    private final CurrentUserService currentUserService;

    @Override
    public List<SearchSocietyDto> searchSociety(SearchSocietyRequest request) {

        if (request.getPageNo() < 0) {
            throw new IllegalArgumentException("Page number cannot be negative");
        }

        if (request.getPageSize() <= 0 || request.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        Long userId = currentUserService.getCurrentUserId();

        int pageNo = request.getPageNo();
        int size = request.getPageSize();

        CriteriaBuilder builder = entityManager.getCriteriaBuilder();

        CriteriaQuery<SearchSocietyDto> query =
                builder.createQuery(SearchSocietyDto.class);

        Root<Society> root = query.from(Society.class);

        boolean hasApartmentFilter =
                StringUtils.hasText(request.getApartmentNumber())
                        || request.getFloorNumber() != null;

        Join<Society, Apartment> join =
                hasApartmentFilter ? root.join("apartments") : null;

        List<Predicate> predicates =
                getSocietyPredicate(builder, root, join, request);

        // Only active societies
        predicates.add(
                builder.isTrue(root.get("active"))
        );

        // Restrict societies to authenticated user's active memberships
        Subquery<Long> accessSubquery = query.subquery(Long.class);

        Root<UserSocietyAccess> accessRoot =
                accessSubquery.from(UserSocietyAccess.class);

        accessSubquery.select(accessRoot.get("society").get("id"));

        accessSubquery.where(
                builder.equal(accessRoot.get("user").get("id"), userId),
                builder.isTrue(accessRoot.get("active")),
                builder.equal(
                        accessRoot.get("society").get("id"),
                        root.get("id")
                )
        );

        predicates.add(builder.exists(accessSubquery));

        query.where(predicates.toArray(new Predicate[0]));

        query.select(builder.construct(
                SearchSocietyDto.class,
                root.get("id"),
                root.get("name"),
                root.get("code"),
                root.get("address"),
                root.get("createdAt")
        ));

        String sortBy = request.getSortBy();

        // Whitelist sort fields rather than accepting arbitrary entity properties
        List<String> allowedSortFields =
                List.of("id", "name", "code", "address", "createdAt");

        if (sortBy == null || !allowedSortFields.contains(sortBy)) {
            sortBy = "createdAt";
        }

        boolean ascending = "asc".equalsIgnoreCase(request.getSortOrder());

        query.orderBy(
                ascending
                        ? builder.asc(root.get(sortBy))
                        : builder.desc(root.get(sortBy))
        );

        query.distinct(hasApartmentFilter);

        return entityManager.createQuery(query)
                .setFirstResult((pageNo - 1) * size)
                .setMaxResults(size)
                .getResultList();
    }

    private List<Predicate> getSocietyPredicate(
            CriteriaBuilder builder,
            Root<Society> societyRoot,
            Join<Society, Apartment> apartmentJoin,
            SearchSocietyRequest request) {

        List<Predicate> predicates = new ArrayList<>();
        if (StringUtils.hasText(request.getName())) {
            predicates.add(
                    builder.like(
                            builder.lower(societyRoot.get("name")),
                            "%" + request.getName().trim().toLowerCase(java.util.Locale.ROOT) + "%"
                    )
            );
        }
        if (StringUtils.hasText(request.getAddress())) {
            predicates.add(builder.like(
                    builder.lower(societyRoot.get("address")),
                    "%" + request.getAddress().toLowerCase(java.util.Locale.ROOT) + "%"
            ));
        }
        if (StringUtils.hasText(request.getCode())) {
            predicates.add(builder.equal(societyRoot.get("code"), request.getCode()));
        }
        if (StringUtils.hasText(request.getApartmentNumber())) {
            predicates.add(builder.equal(apartmentJoin.get("apartmentNumber"), request.getApartmentNumber()));
        }
        if (request.getFloorNumber() != null) {
            predicates.add(builder.equal(apartmentJoin.get("floorNumber"), request.getFloorNumber()));
        }
        return predicates;
    }

}
