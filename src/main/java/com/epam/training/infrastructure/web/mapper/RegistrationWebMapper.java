package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.RegistrationResult;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RegistrationWebMapper {

    @Mapping(target = "password", source = "initialPassword")
    @Mapping(target = "accessToken", source = "accessToken.token")
    @Mapping(target = "tokenType", constant = "Bearer")
    @Mapping(target = "expiresIn", source = "accessToken.expiresIn")
    RegistrationResponse toResponse(RegistrationResult result);
}