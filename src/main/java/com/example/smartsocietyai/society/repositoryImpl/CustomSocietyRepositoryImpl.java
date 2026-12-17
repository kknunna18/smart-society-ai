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
import java.util.Locale;

@Repository
@RequiredArgsConstructor
public class CustomSocietyRepositoryImpl implements CustomSocietyRepository {

    @PersistenceContext
    private EntityManager entityManager;
    private final CurrentUserService currentUserService;

    @Override
    public List<SearchSocietyDto> searchSociety(SearchSocietyRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Search request is required.");
        }
        int pageNo = request.getPageNo() == null ? 0 : request.getPageNo();
        int size = request.getPageSize() == null ? 20 : request.getPageSize();
        if (pageNo < 0) throw new IllegalArgumentException("Page number cannot be negative.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");

        Long userId = currentUserService.getCurrentUserId();
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<SearchSocietyDto> query = builder.createQuery(SearchSocietyDto.class);
        Root<Society> root = query.from(Society.class);

        boolean apartmentFilter = StringUtils.hasText(request.getApartmentNumber())
                || request.getFloorNumber() != null;
        Join<Society, Apartment> apartmentJoin = apartmentFilter ? root.join("apartments") : null;
        List<Predicate> predicates = getSocietyPredicate(builder, root, apartmentJoin, request);
        predicates.add(builder.isTrue(root.get("active")));
        if (apartmentJoin != null) {
            predicates.add(builder.isTrue(apartmentJoin.get("active")));
        }

        Subquery<Long> accessQuery = query.subquery(Long.class);
        Root<UserSocietyAccess> access = accessQuery.from(UserSocietyAccess.class);
        accessQuery.select(access.get("id"));
        accessQuery.where(
                builder.equal(access.get("user").get("id"), userId),
                builder.equal(access.get("society").get("id"), root.get("id")),
                builder.isTrue(access.get("active")),
                builder.isTrue(access.get("society").get("active"))
        );
        predicates.add(builder.exists(accessQuery));

        query.select(builder.construct(SearchSocietyDto.class,
                root.get("id"), root.get("name").alias("societyName"), root.get("code").alias("societyCode"),
                root.get("address"), root.get("createdAt").alias("createdDate")));
        query.where(predicates.toArray(new Predicate[0]));

        List<String> allowedSort = List.of("id", "name", "code", "address", "createdAt");
        String sortBy = request.getSortBy();
        if (sortBy == null || !allowedSort.contains(sortBy)) sortBy = "createdAt";
        boolean ascending = "asc".equalsIgnoreCase(request.getSortOrder());
        query.orderBy(ascending ? builder.asc(root.get(sortBy)) : builder.desc(root.get(sortBy)));
        query.distinct(apartmentFilter);

        return entityManager.createQuery(query)
                .setFirstResult(pageNo * size)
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
            predicates.add(builder.like(builder.lower(societyRoot.get("name")), contains(request.getName())));
        }
        if (StringUtils.hasText(request.getAddress())) {
            predicates.add(builder.like(builder.lower(societyRoot.get("address")), contains(request.getAddress())));
        }
        if (StringUtils.hasText(request.getCode())) {
            predicates.add(builder.equal(builder.lower(societyRoot.get("code")),
                    request.getCode().trim().toLowerCase(Locale.ROOT)));
        }
        if (StringUtils.hasText(request.getApartmentNumber())) {
            predicates.add(builder.equal(builder.lower(apartmentJoin.get("apartmentNumber")),
                    request.getApartmentNumber().trim().toLowerCase(Locale.ROOT)));
        }
        if (request.getFloorNumber() != null) {
            predicates.add(builder.equal(apartmentJoin.get("floorNumber"), request.getFloorNumber()));
        }
        return predicates;
    }

    private String contains(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
