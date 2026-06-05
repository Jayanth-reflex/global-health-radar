package com.ghr.tracker.web.mapper;

import com.ghr.tracker.domain.Disease;
import com.ghr.tracker.web.dto.DiseaseDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DiseaseMapper {
    DiseaseDto toDto(Disease disease);
}
