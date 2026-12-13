package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.domain.model.User;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RegistrationWebMapper {

    @Mapping(target = "username", source = "profile.userName")
    @Mapping(target = "password", source = "initialPassword")
    RegistrationResponse toResponse(ProfileCreationResult<? extends User> result);
}