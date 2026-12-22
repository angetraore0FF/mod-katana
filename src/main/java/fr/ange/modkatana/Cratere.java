package fr.ange.modkatana;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Un cratère par monde. Sa position est tirée au sort une fois, puis il est construit
 * dès qu'un joueur s'en approche assez pour que le terrain soit chargé.
 */
public class Cratere extends SavedData {
    private static final int RAYON = 9;
    private static final int PROFONDEUR = 4;

    private int x;
    private int z;
    private boolean construit;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Cratere::surveiller);
    }

    public static Cratere get(MinecraftServer server) {
        ServerLevel monde = server.overworld();
        return monde.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(() -> choisir(monde), Cratere::lire, null), "modkatana_cratere");
    }

    public BlockPos position() {
        return new BlockPos(x, 64, z);
    }

    private static Cratere choisir(ServerLevel monde) {
        Cratere cratere = new Cratere();
        BlockPos depart = monde.getSharedSpawnPos();
        for (int essai = 0; essai < 32; essai++) {
            double angle = monde.random.nextDouble() * Math.PI * 2;
            int distance = 250 + monde.random.nextInt(150);
            cratere.x = depart.getX() + (int) (Math.cos(angle) * distance);
            cratere.z = depart.getZ() + (int) (Math.sin(angle) * distance);
            var biome = monde.getBiome(new BlockPos(cratere.x, 64, cratere.z));
            if (!biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER)) break;
        }
        cratere.setDirty();
        return cratere;
    }

    private static Cratere lire(CompoundTag tag, HolderLookup.Provider registres) {
        Cratere cratere = new Cratere();
        cratere.x = tag.getInt("x");
        cratere.z = tag.getInt("z");
        cratere.construit = tag.getBoolean("construit");
        return cratere;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registres) {
        tag.putInt("x", x);
        tag.putInt("z", z);
        tag.putBoolean("construit", construit);
        return tag;
    }

    private static void surveiller(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        Cratere cratere = get(server);
        if (cratere.construit) return;
        ServerLevel monde = server.overworld();
        for (ServerPlayer joueur : monde.players()) {
            double dx = joueur.getX() - cratere.x;
            double dz = joueur.getZ() - cratere.z;
            if (dx * dx + dz * dz > 96 * 96 || !chargee(monde, cratere.x, cratere.z)) continue;
            int y = monde.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cratere.x, cratere.z);
            generer(monde, new BlockPos(cratere.x, y - 1, cratere.z));
            cratere.construit = true;
            cratere.setDirty();
            return;
        }
    }

    private static boolean chargee(ServerLevel monde, int x, int z) {
        int marge = RAYON + 4;
        for (int dx = -marge; dx <= marge; dx += marge) {
            for (int dz = -marge; dz <= marge; dz += marge) {
                if (!monde.isLoaded(new BlockPos(x + dx, 64, z + dz))) return false;
            }
        }
        return true;
    }

    /** Creuse le cratère, pose le rocher météorique, la forge, le gardien et le forgeron. */
    public static void generer(ServerLevel monde, BlockPos centre) {
        for (int dx = -RAYON - 1; dx <= RAYON + 1; dx++) {
            for (int dz = -RAYON - 1; dz <= RAYON + 1; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > RAYON + 1) continue;
                if (distance > RAYON) {
                    // bourrelet de roche projetée
                    if (monde.random.nextInt(3) > 0) {
                        poser(monde, centre.offset(dx, 1, dz), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                    }
                    continue;
                }
                int creux = (int) Math.round((1 - (distance / RAYON) * (distance / RAYON)) * PROFONDEUR);
                for (int dy = 8; dy > -creux; dy--) {
                    poser(monde, centre.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
                int tirage = monde.random.nextInt(12);
                BlockState sol = tirage == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                        : tirage == 1 ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                        : tirage < 5 ? Blocks.BASALT.defaultBlockState()
                        : Blocks.BLACKSTONE.defaultBlockState();
                poser(monde, centre.offset(dx, -creux, dz), sol);
                poser(monde, centre.offset(dx, -creux - 1, dz), Blocks.BLACKSTONE.defaultBlockState());
            }
        }
        // rocher central, décalé pour laisser la place au gardien
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy > 2) continue;
                    poser(monde, centre.offset(dx, 1 - PROFONDEUR + dy, dz + 2),
                            ModContent.MINERAI.defaultBlockState());
                }
            }
        }

        invoquer(monde, ModContent.GARDIEN.create(monde), centre.getX() + 0.5,
                centre.getY() - PROFONDEUR + 1, centre.getZ() - 1.5);

        int fx = centre.getX() - RAYON - 4;
        int fz = centre.getZ();
        int fy = monde.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz);
        poser(monde, new BlockPos(fx, fy, fz + 1), Blocks.ANVIL.defaultBlockState());
        poser(monde, new BlockPos(fx, fy, fz - 1), Blocks.BLAST_FURNACE.defaultBlockState());
        poser(monde, new BlockPos(fx - 1, fy, fz + 1), Blocks.SOUL_LANTERN.defaultBlockState());
        invoquer(monde, ModContent.FORGERON.create(monde), fx + 0.5, fy, fz + 0.5);
    }

    private static void invoquer(ServerLevel monde, Mob mob, double x, double y, double z) {
        if (mob == null) return;
        mob.moveTo(x, y, z, 0, 0);
        mob.setPersistenceRequired();
        monde.addFreshEntity(mob);
    }

    /** Ne touche ni aux coffres ni aux blocs incassables. */
    private static void poser(ServerLevel monde, BlockPos pos, BlockState etat) {
        BlockState actuel = monde.getBlockState(pos);
        if (actuel.hasBlockEntity() || actuel.getDestroySpeed(monde, pos) < 0) return;
        monde.setBlockAndUpdate(pos, etat);
    }
}
