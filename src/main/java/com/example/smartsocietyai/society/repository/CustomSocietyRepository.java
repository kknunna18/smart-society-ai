package com.example.smartsocietyai.society.repository;


import com.example.smartsocietyai.society.dto.SearchSocietyDto;
import com.example.smartsocietyai.society.dto.SearchSocietyRequest;

import java.util.List;

public interface CustomSocietyRepository {

    List<SearchSocietyDto> searchSociety(SearchSocietyRequest request);
}
