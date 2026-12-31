package dev.zombiecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Places the automatic turret on the ground. */
public class TurretItem extends Item {
    public TurretItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        TurretEntity turret = ModEntities.TURRET.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (turret == null) return InteractionResult.FAIL;
        float yaw = context.getRotation();
        turret.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        turret.setYRot(yaw);
        turret.setYBodyRot(yaw);
        turret.setYHeadRot(yaw);
        turret.setUpgrade(Upgrade.TURRET.level(context.getItemInHand()));
        level.addFreshEntity(turret);
        context.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}
