package net.cozy.nukemod.launch;

import net.cozy.nukemod.labs.LabItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** The missile that can be seen at both ends of its flight. It only looks dangerous: {@link Strikes} does the rest. */
public class NuclearMissile extends Entity {

    static final int FALL_TICKS = 100;
    private static final double FALL_SPEED = 3; // blocks per tick
    private static final double THRUST = 0.03;
    private static final int RISE_TICKS = 140;

    private int ticksToLive = RISE_TICKS;

    public NuclearMissile(EntityType<? extends NuclearMissile> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    /** Off it goes, from the roof above the console. */
    static void takeOff(ServerLevel level, BlockPos console) {
        int roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING, console.getX(), console.getZ());
        add(level, new Vec3(console.getX() + 0.5, roof, console.getZ() + 0.5), 0.05, RISE_TICKS);
        level.playSound(null, console, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 8, 0.5f);
    }

    /** Down it comes. It hits the ground after FALL_TICKS. */
    static void fall(ServerLevel level, int x, int y, int z) {
        add(level, new Vec3(x + 0.5, y + FALL_SPEED * FALL_TICKS, z + 0.5), -FALL_SPEED, FALL_TICKS);
    }

    private static void add(ServerLevel level, Vec3 from, double speed, int ticks) {
        NuclearMissile missile = LabItems.MISSILE.get().create(level);
        if (missile == null) return;
        missile.setPos(from);
        missile.setDeltaMovement(0, speed, 0);
        missile.ticksToLive = ticks;
        level.addFreshEntity(missile);
    }

    boolean isFalling() {
        return getDeltaMovement().y < 0;
    }

    // Both sides move it by themselves, so that it glides
    @Override
    public void tick() {
        super.tick();
        setPos(position().add(getDeltaMovement()));
        if (!isFalling()) setDeltaMovement(getDeltaMovement().add(0, THRUST, 0));
        if (!level().isClientSide) {
            if (--ticksToLive <= 0) discard();
            return;
        }
        double tail = isFalling() ? getY() + 6 : getY();
        for (int i = 0; i < 6; i++) {
            double y = tail - getDeltaMovement().y * i / 6;
            level().addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, getX() + random.nextGaussian() * 0.3, y, getZ() + random.nextGaussian() * 0.3, 0, 0, 0);
            level().addAlwaysVisibleParticle(ParticleTypes.FLAME, true, getX() + random.nextGaussian() * 0.25, y, getZ() + random.nextGaussian() * 0.25, 0, isFalling() ? 0.1 : -0.2, 0);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        // Would only make it jump
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512 * 512;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
