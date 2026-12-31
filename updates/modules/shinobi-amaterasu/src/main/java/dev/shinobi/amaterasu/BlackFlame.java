package dev.shinobi.amaterasu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

// One saved controller per cast. Water and the fire model can occupy the same
// space because the controller tracks burning surfaces, not replaceable fire blocks.
public final class BlackFlame extends Entity {
    private static final int RADIUS = 5, LIMIT = 64, STEP = 5, SPREAD = 15;
    private static final EntityDataAccessor<CompoundTag> FACES =
            SynchedEntityData.defineId(BlackFlame.class, EntityDataSerializers.COMPOUND_TAG);
    private record Fuel(Block block, Direction face, int age) {}
    private final Map<BlockPos, Fuel> active = new LinkedHashMap<>();
    private final Set<BlockPos> visited = new HashSet<>();
    private UUID owner;

    public BlackFlame(EntityType<? extends BlackFlame> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static boolean place(ServerPlayer player, BlockPos pos, Direction face) {
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, pos)) return false;
        for (BlackFlame fire : level.getEntitiesOfClass(BlackFlame.class, new AABB(pos).inflate(RADIUS + 1))) {
            if (fire.active.containsKey(pos)) return true;
        }
        var fire = new BlackFlame(AmaterasuMod.FLAME.get(), level);
        fire.setPos(Vec3.atCenterOf(pos));
        fire.owner = player.getUUID();
        fire.add(pos, face);
        fire.refresh();
        return level.addFreshEntity(fire);
    }

    private void add(BlockPos pos, Direction face) {
        visited.add(pos);
        active.put(pos, new Fuel(level().getBlockState(pos).getBlock(), face, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FACES, new CompoundTag());
    }

    public long[] surfaces() { return entityData.get(FACES).getLongArray("faces"); }

    private void refresh() {
        // Pack each exposed air/water cell and the sides touching fuel.
        Map<BlockPos, Integer> cells = new LinkedHashMap<>();
        active.forEach((pos, fuel) -> {
            for (Direction face : Direction.values()) {
                if (face != fuel.face && (!visitedHasSpread(pos) || face == Direction.DOWN)) continue;
                BlockPos cell = pos.relative(face);
                if (!level().hasChunkAt(cell)) continue;
                BlockState state = level().getBlockState(cell);
                if (state.isAir() || state.canBeReplaced()) {
                    cells.merge(cell, 1 << face.getOpposite().ordinal(), (a,b) -> a | b);
                }
            }
        });
        long[] pairs = new long[cells.size() * 2];
        int i = 0;
        for (var entry : cells.entrySet()) {
            pairs[i++] = entry.getKey().asLong();
            pairs[i++] = entry.getValue();
        }
        CompoundTag data = new CompoundTag();
        data.putLongArray("faces", pairs);
        entityData.set(FACES, data);
    }

    private boolean visitedHasSpread(BlockPos pos) {
        return !pos.equals(blockPosition()) || visited.size() > 1;
    }

    private static boolean flammable(ServerLevel level, BlockPos pos, BlockState state, Direction face) {
        return !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0 && state.isFlammable(level, pos, face);
    }

    private void spread(ServerLevel level, ServerPlayer caster, BlockPos from) {
        for (Direction direction : Direction.values()) {
            if (visited.size() >= LIMIT) return;
            BlockPos next = from.relative(direction);
            if (visited.contains(next) || next.distSqr(blockPosition()) > RADIUS * RADIUS
                    || !level.hasChunkAt(next) || !level.mayInteract(caster, next)) continue;
            if (flammable(level, next, level.getBlockState(next), direction.getOpposite())) {
                add(next, direction.getOpposite());
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || tickCount % STEP != 0) return;
        ServerPlayer caster = server.getServer().getPlayerList().getPlayer(owner);
        boolean modify = caster != null && caster.level() == server && !caster.isSpectator()
                && server.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK);
        for (BlockPos pos : List.copyOf(active.keySet())) {
            if (!server.hasChunkAt(pos)) continue;
            var fuel = active.get(pos);
            BlockState state = server.getBlockState(pos);
            if (!state.is(fuel.block) || state.isAir()) {
                active.remove(pos);
                continue;
            }
            if (!modify || !server.mayInteract(caster, pos)
                    || caster.blockActionRestricted(server, pos, caster.gameMode.getGameModeForPlayer())) continue;
            // A nonflammable anchor holds just the hit face, even next to wood.
            if (!flammable(server, pos, state, fuel.face)) continue;
            int age = fuel.age + STEP;
            if (age == SPREAD) spread(server, caster, pos);
            int duration = state.is(BlockTags.LEAVES) ? 30 : 55;
            if (age < duration) {
                active.put(pos, new Fuel(fuel.block, fuel.face, age));
                continue;
            }
            active.remove(pos);
            if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, pos, state, caster)).isCanceled()) continue;
            state.onCaughtFire(server, pos, fuel.face, caster);
            if (server.getBlockState(pos) == state) server.removeBlock(pos, false);
            server.sendParticles(ParticleTypes.SMOKE, pos.getX()+0.5, pos.getY()+0.6, pos.getZ()+0.5, 3, 0.2, 0.2, 0.2, 0.02);
        }
        if (active.isEmpty()) {
            discard();
            return;
        }
        refresh();
        long[] cells = surfaces();
        if (cells.length == 0) return;
        if (random.nextInt(6) == 0) {
            BlockPos p = BlockPos.of(cells[random.nextInt(cells.length / 2) * 2]);
            server.playSound(null, p, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.4f, 0.85f);
        }
        if (caster == null || caster.level() != server || caster.isSpectator()) return;
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBoxForCulling())) {
            if (target.hasData(AmaterasuMod.BURN) || !Burn.canBurn(caster, target)) continue;
            for (int i = 0; i < cells.length; i += 2) {
                if (target.getBoundingBox().intersects(new AABB(BlockPos.of(cells[i])))) {
                    Burn.ignite(caster, target, 4);
                    break;
                }
            }
        }
    }

    @Override public AABB getBoundingBoxForCulling() { return new AABB(blockPosition()).inflate(RADIUS + 1); }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putUUID("Owner", owner);
        tag.putLongArray("Visited", visited.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag list = new ListTag();
        active.forEach((pos, fuel) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.putString("Block", BuiltInRegistries.BLOCK.getKey(fuel.block).toString());
            entry.putInt("Face", fuel.face.ordinal());
            entry.putInt("Age", fuel.age);
            list.add(entry);
        });
        tag.put("Active", list);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.getUUID("Owner");
        for (long pos : tag.getLongArray("Visited")) visited.add(BlockPos.of(pos));
        for (Tag item : tag.getList("Active", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) item;
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(entry.getString("Block")));
            active.put(BlockPos.of(entry.getLong("Pos")), new Fuel(block,
                    Direction.from3DDataValue(entry.getInt("Face")), entry.getInt("Age")));
        }
    }
}
