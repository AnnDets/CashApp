package edu.bsu.cashstorage.controller;

import edu.bsu.cashstorage.api.APIs;
import edu.bsu.cashstorage.dto.place.SearchPlaceDTO;
import edu.bsu.cashstorage.dto.place.SimplePlaceDTO;
import edu.bsu.cashstorage.entity.Place;
import edu.bsu.cashstorage.entity.User;
import edu.bsu.cashstorage.entity.projection.PlaceProjection;
import edu.bsu.cashstorage.mapper.PlaceMapper;
import edu.bsu.cashstorage.service.PlaceService;
import edu.bsu.cashstorage.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(APIs.Server.API_V1_PLACES)
public class PlaceController {
    private final PlaceService placeService;
    private final UserService userService;
    private final PlaceMapper placeMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimplePlaceDTO createPlace(@RequestBody SimplePlaceDTO simplePlaceDTO) {
        User user = userService.getCurrentUser();
        Place entity = placeMapper.toEntity(simplePlaceDTO, user);
        Place createdPlace = placeService.createPlace(entity);
        return placeMapper.toSimpleDTO(createdPlace);
    }

    @PatchMapping(APIs.Server.ID_PATH)
    public SimplePlaceDTO patchPlace(@PathVariable(APIs.Params.ID) UUID placeId,
                                     @RequestBody SimplePlaceDTO simplePlaceDTO) {
        User user = userService.getCurrentUser();
        Place updated = placeMapper.toEntity(simplePlaceDTO, user);
        Place patchedPlace = placeService.patchPlace(placeId, updated);
        return placeMapper.toSimpleDTO(patchedPlace);
    }

    @DeleteMapping(APIs.Server.ID_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePlace(@PathVariable(APIs.Params.ID) UUID placeId) {
        placeService.removePlace(placeId);
    }

    @GetMapping(APIs.Server.SEARCH_PATH)
    public List<SearchPlaceDTO> getUserPlaces(@RequestParam String search) {
        User user = userService.getCurrentUser();
        List<PlaceProjection> places = placeService.searchUserPlaces(search, user.getId());
        return placeMapper.toSearchPlaceDTO(places);
    }
}