package vn.coopfood.kph.platform.identity;

import java.util.UUID;

public record StoreMembership(UUID storeId, String storeCode, String storeName, Role role) {
}
