package edu.bsu.cashstorage.mapper;

import edu.bsu.cashstorage.dto.config.IdDTO;
import edu.bsu.cashstorage.dto.place.SearchPlaceDTO;
import edu.bsu.cashstorage.dto.place.SimplePlaceDTO;
import edu.bsu.cashstorage.entity.Place;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.entity.projection.PlaceProjection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValueCheckStrategy;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        uses = {UserMapper.class},
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        imports = Set.class)
public interface PlaceMapper {

    SimplePlaceDTO toSimpleDTO(Place place);

    @Mapping(target = "isDefault", ignore = true)
    @Mapping(target = "id", source = "simplePlaceDTO.id")
    @Mapping(target = "usedBy", expression = "java(Set.of(user))")
    Place toEntity(SimplePlaceDTO simplePlaceDTO, User user);

    List<SearchPlaceDTO> toSearchPlaceDTO(List<PlaceProjection> places);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "usedBy", ignore = true)
    @Mapping(target = "description", source = "description", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patchEntity(Place update, @MappingTarget Place fromDB);

    @Mapping(target = "isDefault", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "usedBy", ignore = true)
    Place toEntity(IdDTO dto);
}
