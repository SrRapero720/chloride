package me.srrapero720.chloride.impl;

import dev.ryanhcode.sable.companion.SableCompanion;
import me.srrapero720.chloride.Chloride;
import net.minecraft.client.Camera;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

//import org.valkyrienskies.mod.common.VSGameUtilsKt;

public class EntityCulling {
    public static final boolean VS_I = Chloride.installed("valkyrienskies");
    public static final boolean SABLE_I = Chloride.installed("sable");
    // SHIP MODS MEASURE ONE 3D DISTANCE AGAINST THE HORIZONTAL LIMIT, THE VERTICAL LIMIT IS NOT USED
    public static final boolean SHIPS = SABLE_I;

    // RENDER THREAD ONLY: THE KEYS GROW TO THE BIGGEST ENTITY COUNT SEEN, THE COUNT SIZES THE LIST OF THE NEXT FRAME
    private static double[] distances = new double[256];
    private static int count = 16;

    /** Returns the {@code limit} entities nearest to the camera, plus the one the camera follows. */
    public static List<Entity> nearest(final Iterable<Entity> entities, final Camera camera, final int limit) {
        final Entity self = camera.getEntity();
        final Vec3 position = camera.getPosition();
        // A FRESH LIST PER FRAME: A REUSED ONE WOULD KEEP THE LAST LEVEL REACHABLE AFTER LEAVING THE WORLD
        final List<Entity> nearest = new ArrayList<>(limit > 0 ? count + 1 : 1);
        boolean own = false;
        for (final Entity entity: entities) {
            if (entity == self) own = true;
            else if (limit > 0) nearest.add(entity);
        }

        final int size = nearest.size();
        if (size > 0) count = size;
        // NOTHING WAS COPIED UNDER A LIMIT OF ZERO, THE SELECTION ONLY RUNS WITH ENTITIES TO DROP
        if (size > 0 && size > limit) {
            if (distances.length < size) distances = new double[size + (size >> 1)];
            final double[] keys = distances;
            for (int i = 0; i < size; i++) keys[i] = nearest.get(i).distanceToSqr(position);

            // QUICKSELECT: PARTITIONS UNTIL THE limit NEAREST SIT AT THE FRONT, THEIR ORDER DOES NOT MATTER
            final int last = limit - 1;
            int low = 0;
            int high = size - 1;
            while (low < high) {
                final double pivot = keys[(low + high) >>> 1];
                int i = low;
                int j = high;
                while (i <= j) {
                    while (keys[i] < pivot) i++;
                    while (keys[j] > pivot) j--;
                    if (i > j) break;
                    final double key = keys[i];
                    keys[i] = keys[j];
                    keys[j] = key;
                    nearest.set(j, nearest.set(i, nearest.get(j)));
                    i++;
                    j--;
                }
                if (last <= j) high = j;
                else if (last >= i) low = i;
                else break;
            }
            nearest.subList(limit, size).clear();
        }
        if (own) nearest.add(self);
        return nearest;
    }

    /** True when the id is in the list, by itself or through a {@code modid:all} entry. */
    public static boolean isWhitelisted(final ResourceLocation entityOrTile, final List<ResourceLocation> configValue) {
        for (final ResourceLocation item: configValue) {
            if (entityOrTile.equals(item)) return true;

            // Wildcard check
            if (entityOrTile.getNamespace().equals(item.getNamespace()) && item.getPath().equals("all"))
                return true;
        }
        return false;
    }

    /** True while the block entity is within the culling limits around the camera. */
    public static boolean isEntityInRange(final BlockEntity tile, final Vec3 cam, final int maxHeight, final int maxDistanceSqr) {
        return isEntityInRange(tile.getLevel(), tile.getBlockPos().getCenter(), cam, maxHeight, maxDistanceSqr);
    }

    /** True while the entity is within the culling limits around the camera. */
    public static boolean isEntityInRange(final Entity entity, final double camX, final double camY, final double camZ, final int maxHeight, final int maxDistanceSqr) {
        return isEntityInRange(entity.level(), entity.position(), new Vec3(camX, camY, camZ), maxHeight, maxDistanceSqr);
    }

    private static boolean isEntityInRange(Level level, final Vec3 position, final Vec3 camera, final int maxHeight, final int maxDistanceSquared) {
//        if (VS_I) {
//            return VSGameUtilsKt.squaredDistanceBetweenInclShips(level, position.x, position.y, position.z, camera.x, camera.y, camera.z) < maxDistanceSquared;
//        }
        if (SABLE_I) {
            return SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, position, camera) <= maxDistanceSquared;
        }
        if (Math.abs(position.y - camera.y - 4) < maxHeight) {
            final double x = position.x - camera.x;
            final double z = position.z - camera.z;

            return x * x + z * z < maxDistanceSquared;
        }

        return false;
    }
}
