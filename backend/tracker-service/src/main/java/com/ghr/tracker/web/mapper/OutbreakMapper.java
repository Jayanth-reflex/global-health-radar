package com.ghr.tracker.web.mapper;

import com.ghr.tracker.domain.OutbreakAlert;
import com.ghr.tracker.web.dto.OutbreakDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OutbreakMapper {
    OutbreakDto toDto(OutbreakAlert alert);
}
