package edu.bsu.cashstorage.repository;

import edu.bsu.cashstorage.entity.Place;
import edu.bsu.cashstorage.entity.projection.PlaceProjection;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlaceRepository extends ListCrudRepository<Place, UUID> {

    @Query("""
            SELECT p.id as id,
                           p.description as description,
                           p.isDefault as isDefault,
                           (CASE WHEN u.id IS NOT NULL THEN true ELSE false END) as isOwned
                    FROM Place p
                    LEFT JOIN p.usedBy u ON u.id = :authorId
                    WHERE p.description ILIKE %:description%
                    ORDER BY
                        CASE WHEN u.id IS NOT NULL THEN 0 ELSE 1 END,
                        p.description ASC
            """)
    List<PlaceProjection> findPlacesByDescriptionAndAuthor(
            @Param("description") String description,
            @Param("authorId") UUID authorId
    );

    Optional<Place> findByDescription(String description);
}