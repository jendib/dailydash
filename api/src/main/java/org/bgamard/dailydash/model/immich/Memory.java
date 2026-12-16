package org.bgamard.dailydash.model.immich;

import java.util.List;

public record Memory(List<Asset> assets) {
    public record Asset(String id, String type, String localDateTime) {}
}
