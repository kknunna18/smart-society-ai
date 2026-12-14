package com.example.smartsocietyai.society.repositoryImpl;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.society.dto.SearchSocietyDto;
import com.example.smartsocietyai.society.dto.SearchSocietyRequest;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.CustomSocietyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;

import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Repository
public class CustomSocietyRepositoryImpl implements CustomSocietyRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<SearchSocietyDto> searchSociety(SearchSocietyRequest request) {

        int pageNo = request.getPageNo();
        int size = request.getPageSize();

        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<SearchSocietyDto> query = builder.createQuery(SearchSocietyDto.class);
        Root<Society> root = query.from(Society.class);

        boolean hasApartmentFilter = StringUtils.hasText(request.getApartmentNumber())
                || request.getFloorNumber() != null;
        Join<Society, Apartment> join = hasApartmentFilter ? root.join("apartments") : null;

        List<Predicate> predicates = getSocietyPredicate(builder, root, join, request);
        query.where(predicates.toArray(new Predicate[0]));
        query.select(builder.construct(SearchSocietyDto.class,
                root.get("id").alias("id"),
                root.get("name").alias("societyName"),
                root.get("code").alias("societyCode"),
                root.get("address").alias("address"),
                root.get("createdAt").alias("createdDate")
        ));
        query.orderBy(request.getSortOrder().equals("asc") ? builder.asc(root.get(request.getSortBy())) : builder.desc(root.get(request.getSortBy())));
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
        if (StringUtils.hasLength(request.getName())) {
            predicates.add(builder.like(societyRoot.get("name"), request.getName()));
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
