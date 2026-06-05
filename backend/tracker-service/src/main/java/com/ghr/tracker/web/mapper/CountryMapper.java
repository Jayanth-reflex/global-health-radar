package com.ghr.tracker.web.mapper;

import com.ghr.tracker.domain.Country;
import com.ghr.tracker.web.dto.CountryDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CountryMapper {
    CountryDto toDto(Country country);
}
