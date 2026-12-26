package net.cozy.nukemod.labs;

import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A weapon that is fired with the use button and takes ammunition out of the inventory. */
abstract class GunItem extends Item {

    private final Supplier<Item> ammo;
    private final int cooldown; // ticks

    GunItem(Supplier<Item> ammo, int cooldown) {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
        this.ammo = ammo;
        this.cooldown = cooldown;
    }

    abstract void fire(ServerLevel level, Player player);

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        boolean free = player.getAbilities().instabuild;
        ItemStack round = findAmmo(player);
        if (round.isEmpty() && !free) {
            player.displayClientMessage(Component.translatable("message.nukemod.no_ammo", ammo.get().getDescription()).withStyle(ChatFormatting.RED), true);
            if (!level.isClientSide) {
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.4f);
                player.getCooldowns().addCooldown(this, 10);
            }
            return InteractionResultHolder.fail(gun);
        }
        if (level instanceof ServerLevel server) {
            fire(server, player);
            if (!free) round.shrink(1);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        player.getCooldowns().addCooldown(this, cooldown);
        return InteractionResultHolder.consume(gun);
    }

    /** How far a shot goes before it hits a block. */
    static Vec3 reach(ServerLevel level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        return level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    /** Who a shot hits on its way there, or null. */
    @Nullable
    static EntityHitResult aim(ServerLevel level, Player player, Vec3 end) {
        Vec3 eye = player.getEyePosition();
        return ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1),
                entity -> entity instanceof LivingEntity && entity.isPickable() && !entity.isSpectator(), 0.3f);
    }

    /** To the side of the eyes and below them. */
    static Vec3 muzzle(Player player) {
        Vec3 look = player.getLookAngle();
        return player.getEyePosition().add(look.scale(1.2)).add(look.cross(new Vec3(0, 1, 0)).normalize().scale(0.3)).add(0, -0.25, 0);
    }

    private ItemStack findAmmo(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ammo.get())) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.nukemod.ammo", ammo.get().getDescription()).withStyle(ChatFormatting.DARK_GRAY));
    }

    // Held with both hands, pointing at what the player looks at
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        });
    }
}
