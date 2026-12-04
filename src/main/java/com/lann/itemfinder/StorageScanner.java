package com.lann.itemfinder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StorageScanner {
    private static final int MAX_RESULTS = 500;

    private static void scanBlockEntities(ServerLevel serverLevel, BlockPos center, int radius,
                                          BlockEntityScanner scanner) {
        int minChunkX = (center.getX() - radius) >> 4;
        int maxChunkX = (center.getX() + radius) >> 4;
        int minChunkZ = (center.getZ() - radius) >> 4;
        int maxChunkZ = (center.getZ() + radius) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                var chunkAccess = serverLevel.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
                if (!(chunkAccess instanceof LevelChunk chunk)) continue;

                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    BlockPos pos = entry.getKey();
                    if (Math.abs(pos.getX() - center.getX()) > radius
                        || Math.abs(pos.getY() - center.getY()) > radius
                        || Math.abs(pos.getZ() - center.getZ()) > radius) {
                        continue;
                    }
                    BlockEntity blockEntity = entry.getValue();
                    if (blockEntity != null && !blockEntity.isRemoved()) {
                        scanner.scan(pos, blockEntity);
                    }
                }
            }
        }
    }

    @FunctionalInterface
    private interface BlockEntityScanner {
        void scan(BlockPos pos, BlockEntity blockEntity);
    }

    /**
     * Full entity type id (e.g. {@code minecraft:oak_chest_boat}), so the client
     * can resolve the translated name via {@code EntityType.getDescription()}.
     */
    static String entityId(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    public static class SearchResult {
        public final BlockPos pos;
        public final String containerType;
        public final int count;
        public final Map<String, Integer> items;

        public SearchResult(BlockPos pos, String containerType, int count) {
            this.pos = pos;
            this.containerType = containerType;
            this.count = count;
            this.items = new HashMap<>();
        }

        public SearchResult(BlockPos pos, String containerType, int count, Map<String, Integer> items) {
            this.pos = pos;
            this.containerType = containerType;
            this.count = count;
            this.items = items;
        }

        /**
         * Legacy string form, kept for logs only. Player-visible text must go
         * through {@link ResultFormatter} (client side) so it is translated.
         */
        public String format() {
            return ContainerDisplayNames.displayNameForId(containerType) +
                   " at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() +
                   " → " + count + " item";
        }
    }

    public static List<SearchResult> scanExact(MinecraftServer server, ServerLevel serverLevel,
                                                String playerName, BlockPos center,
                                                int radius, String targetItemId) {
        List<SearchResult> results = new ArrayList<>();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    var blockState = serverLevel.getBlockState(pos);
                    if (blockState.isAir() || !blockState.hasBlockEntity()) continue;
                    BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
                    if (blockEntity == null) continue;
                    if (blockEntity instanceof EnderChestBlockEntity) {
                        var serverPlayer = server.getPlayerList().getPlayerByName(playerName);
                        if (serverPlayer != null) {
                            Map<String, Integer> items = new HashMap<>();
                            int found = countMatchingExact(serverPlayer.getEnderChestInventory(), targetItemId, items);
                            if (found > 0) results.add(new SearchResult(pos, "minecraft:ender_chest", found, items));
                        }
                        continue;
                    }
                    if (blockEntity instanceof DecoratedPotBlockEntity) {
                        Map<String, Integer> items = new HashMap<>();
                        int found = countMatchingExact((Container) blockEntity, targetItemId, items);
                        if (found > 0) results.add(new SearchResult(pos, "minecraft:decorated_pot", found, items));
                        continue;
                    }
                    Map<String, Integer> items = new HashMap<>();
                    int found = countMatchingExact(serverLevel, pos, blockEntity, targetItemId, items);
                    if (found > 0) {
                        String blockId = ContainerDisplayNames.blockIdFull(blockEntity);
                        results.add(new SearchResult(pos, blockId, found, items));
                    }
                }
            }
        }

        AABB searchBox = new AABB(
            center.getX() - radius, center.getY() - radius, center.getZ() - radius,
            center.getX() + radius, center.getY() + radius, center.getZ() + radius
        );

        List<Entity> entities = serverLevel.getEntities(null, searchBox);
        for (Entity entity : entities) {
            Container container = null;
            String typeName = null;

            if (entity instanceof MinecartChest minecart) {
                container = minecart;
                typeName = "minecraft:chest_minecart";
            } else if (entity instanceof AbstractChestBoat chestBoat) {
                container = chestBoat;
                typeName = entityId(chestBoat);
            } else if (entity instanceof MinecartHopper hopper) {
                container = hopper;
                typeName = "minecraft:hopper_minecart";
            }

            if (container != null && typeName != null) {
                Map<String, Integer> items = new HashMap<>();
                int found = countMatchingExact(container, targetItemId, items);
                if (found > 0) {
                    BlockPos entityPos = entity.blockPosition();
                    results.add(new SearchResult(entityPos, typeName, found, items));
                }
            } else {
                Map<String, Integer> items = new HashMap<>();
                int found = countMatchingExact(entity, targetItemId, items);
                if (found > 0) {
                    results.add(new SearchResult(entity.blockPosition(), entityId(entity), found, items));
                }
            }
        }

        return results;
    }

    public static List<SearchResult> scanSuffix(MinecraftServer server, ServerLevel serverLevel,
                                                 String playerName, BlockPos center,
                                                 int radius, String suffix) {
        List<SearchResult> results = new ArrayList<>();
        String lowerSuffix = suffix.toLowerCase().trim();
        if (lowerSuffix.isEmpty()) return results;

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    var blockState = serverLevel.getBlockState(pos);
                    if (blockState.isAir() || !blockState.hasBlockEntity()) continue;
                    BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
                    if (blockEntity == null) continue;
                    Map<String, Integer> items = new HashMap<>();
                    int found = countMatchingSuffix(serverLevel, pos, blockEntity, lowerSuffix, items);
                    if (found > 0) {
                        String blockId = ContainerDisplayNames.blockIdFull(blockEntity);
                        results.add(new SearchResult(pos, blockId, found, items));
                    }
                }
            }
        }

        AABB searchBox = new AABB(
            center.getX() - radius, center.getY() - radius, center.getZ() - radius,
            center.getX() + radius, center.getY() + radius, center.getZ() + radius
        );
        for (Entity entity : serverLevel.getEntities(null, searchBox)) {
            Map<String, Integer> items = new HashMap<>();
            int found = countMatchingSuffix(entity, lowerSuffix, items);
            if (found > 0 && results.size() < MAX_RESULTS) {
                results.add(new SearchResult(entity.blockPosition(), entityId(entity), found, items));
            }
        }
        return results;
    }

    public static List<SearchResult> scanContains(MinecraftServer server, ServerLevel serverLevel,
                                                   String playerName, BlockPos center,
                                                   int radius, String query) {
        List<SearchResult> results = new ArrayList<>();
        String lowerQuery = query.toLowerCase().trim();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    var blockState = serverLevel.getBlockState(pos);
                    if (blockState.isAir() || !blockState.hasBlockEntity()) continue;
                    BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
                    if (blockEntity == null) continue;
                    if (blockEntity instanceof EnderChestBlockEntity) {
                        var serverPlayer = server.getPlayerList().getPlayerByName(playerName);
                        if (serverPlayer != null) {
                            Map<String, Integer> items = new HashMap<>();
                            int found = countMatchingContains(serverPlayer.getEnderChestInventory(), lowerQuery, items);
                            if (found > 0) results.add(new SearchResult(pos, "minecraft:ender_chest", found, items));
                        }
                        continue;
                    }
                    if (blockEntity instanceof DecoratedPotBlockEntity) {
                        Map<String, Integer> items = new HashMap<>();
                        int found = countMatchingContains((Container) blockEntity, lowerQuery, items);
                        if (found > 0) results.add(new SearchResult(pos, "minecraft:decorated_pot", found, items));
                        continue;
                    }
                    Map<String, Integer> items = new HashMap<>();
                    int found = countMatchingContains(serverLevel, pos, blockEntity, lowerQuery, items);
                    if (found > 0) {
                        String blockId = ContainerDisplayNames.blockIdFull(blockEntity);
                        results.add(new SearchResult(pos, blockId, found, items));
                    }
                }
            }
        }

        AABB searchBox = new AABB(
            center.getX() - radius, center.getY() - radius, center.getZ() - radius,
            center.getX() + radius, center.getY() + radius, center.getZ() + radius
        );
        for (Entity entity : serverLevel.getEntities(null, searchBox)) {
            Container container = null;
            String typeName = null;
            if (entity instanceof MinecartChest m) { container = m; typeName = "minecraft:chest_minecart"; }
            else if (entity instanceof AbstractChestBoat b) { container = b; typeName = entityId(b); }
            else if (entity instanceof MinecartHopper h) { container = h; typeName = "minecraft:hopper_minecart"; }
            if (container != null) {
                Map<String, Integer> items = new HashMap<>();
                int found = countMatchingContains(container, lowerQuery, items);
                if (found > 0) results.add(new SearchResult(entity.blockPosition(), typeName, found, items));
            } else {
                Map<String, Integer> items = new HashMap<>();
                int found = countMatchingContains(entity, lowerQuery, items);
                if (found > 0) results.add(new SearchResult(entity.blockPosition(), entityId(entity), found, items));
            }
        }

        return results;
    }

    private static int countMatchingExact(Container container, String targetItemId, Map<String, Integer> items) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                if (itemId.equals(targetItemId)) {
                    total += stack.getCount();
                    items.merge(itemId, stack.getCount(), Integer::sum);
                }
            }
        }
        return total;
    }

    private static int countMatchingExact(ServerLevel level, BlockPos pos, BlockEntity blockEntity,
                                          String targetItemId, Map<String, Integer> items) {
        if (blockEntity instanceof Container container) {
            int found = countMatchingExact(container, targetItemId, items);
            if (found > 0) return found;
        }

        ResourceHandler<ItemResource> handler = Capabilities.Item.BLOCK.getCapability(
            level,
            pos,
            blockEntity.getBlockState(),
            blockEntity,
            null
        );
        if (handler == null) {
            for (Direction direction : Direction.values()) {
                handler = Capabilities.Item.BLOCK.getCapability(
                    level, pos, blockEntity.getBlockState(), blockEntity, direction
                );
                if (handler != null) break;
            }
        }
        return countMatchingExact(handler, targetItemId, items);
    }

    private static int countMatchingExact(Entity entity, String targetItemId, Map<String, Integer> items) {
        ResourceHandler<ItemResource> handler = Capabilities.Item.ENTITY.getCapability(entity, null);
        int found = countMatchingExact(handler, targetItemId, items);
        if (found > 0) return found;
        for (Direction direction : Direction.values()) {
            handler = Capabilities.Item.ENTITY_AUTOMATION.getCapability(entity, direction);
            found = countMatchingExact(handler, targetItemId, items);
            if (found > 0) return found;
        }
        return 0;
    }

    private static int countMatchingExact(ResourceHandler<ItemResource> handler,
                                          String targetItemId, Map<String, Integer> items) {
        if (handler == null) return 0;

        int total = 0;
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            if (resource == null || resource.isEmpty()) continue;
            String itemId = BuiltInRegistries.ITEM.getKey(resource.getItem()).getPath();
            long amount = handler.getAmountAsLong(slot);
            if (itemId.equals(targetItemId) && amount > 0) {
                int count = (int) Math.min(amount, Integer.MAX_VALUE);
                total += count;
                items.merge(itemId, count, Integer::sum);
            }
        }
        return total;
    }

    private static int countMatchingContains(Container container, String query, Map<String, Integer> items) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase();
                String displayName = stack.getHoverName().getString().toLowerCase();
                if (itemId.contains(query) || displayName.contains(query)) {
                    total += stack.getCount();
                    items.merge(itemId, stack.getCount(), Integer::sum);
                }
            }
        }
        return total;
    }

    private static int countMatchingContains(ServerLevel level, BlockPos pos, BlockEntity blockEntity,
                                             String query, Map<String, Integer> items) {
        if (blockEntity instanceof Container container) {
            int found = countMatchingContains(container, query, items);
            if (found > 0) return found;
        }

        ResourceHandler<ItemResource> handler = Capabilities.Item.BLOCK.getCapability(
            level, pos, blockEntity.getBlockState(), blockEntity, null
        );
        if (handler == null) {
            for (Direction direction : Direction.values()) {
                handler = Capabilities.Item.BLOCK.getCapability(
                    level, pos, blockEntity.getBlockState(), blockEntity, direction
                );
                if (handler != null) break;
            }
        }
        return countMatchingContains(handler, query, items);
    }

    private static int countMatchingContains(Entity entity, String query, Map<String, Integer> items) {
        ResourceHandler<ItemResource> handler = Capabilities.Item.ENTITY.getCapability(entity, null);
        int found = countMatchingContains(handler, query, items);
        if (found > 0) return found;
        for (Direction direction : Direction.values()) {
            handler = Capabilities.Item.ENTITY_AUTOMATION.getCapability(entity, direction);
            found = countMatchingContains(handler, query, items);
            if (found > 0) return found;
        }
        return 0;
    }

    private static int countMatchingContains(ResourceHandler<ItemResource> handler,
                                             String query, Map<String, Integer> items) {
        if (handler == null) return 0;

        int total = 0;
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            if (resource == null || resource.isEmpty()) continue;
            String itemId = BuiltInRegistries.ITEM.getKey(resource.getItem()).getPath().toLowerCase();
            String displayName = resource.getHoverName().getString().toLowerCase();
            long amount = handler.getAmountAsLong(slot);
            if ((itemId.contains(query) || displayName.contains(query)) && amount > 0) {
                int count = (int) Math.min(amount, Integer.MAX_VALUE);
                total += count;
                items.merge(itemId, count, Integer::sum);
            }
        }
        return total;
    }

    private static int countMatchingSuffix(ServerLevel level, BlockPos pos, BlockEntity blockEntity,
                                           String suffix, Map<String, Integer> items) {
        if (blockEntity instanceof Container container) {
            int found = countMatchingSuffix(container, suffix, items);
            if (found > 0) return found;
        }

        ResourceHandler<ItemResource> handler = Capabilities.Item.BLOCK.getCapability(
            level, pos, blockEntity.getBlockState(), blockEntity, null
        );
        if (handler == null) {
            for (Direction direction : Direction.values()) {
                handler = Capabilities.Item.BLOCK.getCapability(
                    level, pos, blockEntity.getBlockState(), blockEntity, direction
                );
                if (handler != null) break;
            }
        }
        return countMatchingSuffix(handler, suffix, items);
    }

    private static int countMatchingSuffix(Entity entity, String suffix, Map<String, Integer> items) {
        ResourceHandler<ItemResource> handler = Capabilities.Item.ENTITY.getCapability(entity, null);
        int found = countMatchingSuffix(handler, suffix, items);
        if (found > 0) return found;
        for (Direction direction : Direction.values()) {
            handler = Capabilities.Item.ENTITY_AUTOMATION.getCapability(entity, direction);
            found = countMatchingSuffix(handler, suffix, items);
            if (found > 0) return found;
        }
        return 0;
    }

    private static int countMatchingSuffix(Container container, String suffix, Map<String, Integer> items) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase();
                if (itemId.endsWith(suffix)) {
                    int count = stack.getCount();
                    total += count;
                    items.merge(itemId, count, Integer::sum);
                }
            }
        }
        return total;
    }

    private static int countMatchingSuffix(ResourceHandler<ItemResource> handler,
                                           String suffix, Map<String, Integer> items) {
        if (handler == null) return 0;
        int total = 0;
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            if (resource == null || resource.isEmpty()) continue;
            String itemId = BuiltInRegistries.ITEM.getKey(resource.getItem()).getPath().toLowerCase();
            long amount = handler.getAmountAsLong(slot);
            if (itemId.endsWith(suffix) && amount > 0) {
                int count = (int) Math.min(amount, Integer.MAX_VALUE);
                total += count;
                items.merge(itemId, count, Integer::sum);
            }
        }
        return total;
    }
}
