package edu.bsu.cashstorage.dto.place;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class SearchPlaceDTO extends SimplePlaceDTO {
    private Boolean isOwned;
}
