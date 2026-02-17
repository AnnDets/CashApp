package edu.bsu.cashstorage.entity.projection;

import java.util.UUID;

public interface PlaceProjection {
    UUID getId();
    String getDescription();
    boolean getIsOwned();
}
