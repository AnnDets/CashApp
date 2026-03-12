package edu.bsu.cashstorage.service;

import edu.bsu.cashstorage.entity.Place;
import edu.bsu.cashstorage.entity.projection.PlaceProjection;
import edu.bsu.cashstorage.mapper.PlaceMapper;
import edu.bsu.cashstorage.repository.PlaceRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlaceService {

    private final PlaceRepository placeRepository;
    private final PlaceMapper placeMapper;

    public void removePlace(UUID placeId) {
        if (!placeRepository.existsById(placeId)) {
            throw new EntityNotFoundException("Place not found");
        }
        placeRepository.deleteById(placeId);
    }

    public List<PlaceProjection> searchUserPlaces(String search, UUID userId) {
        return placeRepository.findPlacesByDescriptionAndAuthor(search, userId);
    }

    // return existing one, if user try to save new
    public Place createPlace(Place entity) {
        return placeRepository.findByDescription(entity.getDescription())
                .orElseGet(() -> placeRepository.save(entity));
    }

    public Place patchPlace(UUID placeId, Place updated) {
        Place fromDB = placeRepository.findById(placeId)
                .orElseThrow(() -> new EntityNotFoundException("Place not found"));
        placeMapper.patchEntity(updated, fromDB);
        return placeRepository.save(fromDB);
    }
}