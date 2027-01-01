package dev.zombiecraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Puts a tank down on the ground or, for the amphibious one, on water. */
public class TankItem extends Item {
    private final boolean amphibious;

    public TankItem(boolean amphibious, Properties properties) {
        super(properties);
        this.amphibious = amphibious;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        TankEntity tank = (amphibious ? ModEntities.AMPHIBIOUS_TANK : ModEntities.TANK).create(server, EntitySpawnReason.SPAWN_ITEM_USE);
        if (tank == null) return InteractionResult.FAIL;
        Vec3 at = hit.getLocation();
        float yaw = player.getYRot();
        tank.setPos(at.x, at.y + 0.05, at.z);
        tank.setYRot(yaw);
        tank.setYBodyRot(yaw);
        tank.setYHeadRot(yaw);
        if (!server.noCollision(tank)) return InteractionResult.FAIL;
        server.addFreshEntity(tank);
        ItemStack stack = player.getItemInHand(hand);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
