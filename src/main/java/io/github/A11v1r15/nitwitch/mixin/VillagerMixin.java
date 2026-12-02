package io.github.A11v1r15.nitwitch.mixin;

import io.github.A11v1r15.nitwitch.NitwitchModEntityTypes;
import io.github.A11v1r15.nitwitch.mobs.TheNitwitch;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static io.github.A11v1r15.nitwitch.Nitwitch.LOGGER;


@Mixin(Villager.class)
public abstract class VillagerMixin extends AbstractVillager {

	public VillagerMixin(EntityType<? extends AbstractVillager> entityType, Level level) {
		super(entityType, level);
	}

	@Shadow
	public abstract VillagerData getVillagerData();
	@Shadow
	private void releaseAllPois() {};
	@Shadow
	private GossipContainer getGossips() {return null;};

	@Inject(
		method = "thunderHit",
		at = @At("HEAD"),
		cancellable = true
	)
	private void nitwitch$changeThunderHit(ServerLevel serverLevel, LightningBolt lightningBolt, CallbackInfo ci) {
		VillagerProfession profession = this.getVillagerData().getProfession();
		TheNitwitch nitwitch = null;
		if (profession.equals(VillagerProfession.NITWIT)) {
			nitwitch = NitwitchModEntityTypes.NITWITCH.create(serverLevel);
		}
		if (nitwitch != null) {
			LOGGER.info("Villager {} was struck by lightning {}.", this, lightningBolt);
			nitwitch.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
			nitwitch.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(nitwitch.blockPosition()), MobSpawnType.CONVERSION, (SpawnGroupData) null);
			nitwitch.setNoAi(this.isNoAi());
			if (this.hasCustomName()) {
				nitwitch.setCustomName(this.getCustomName());
				nitwitch.setCustomNameVisible(this.isCustomNameVisible());
			}
			nitwitch.setPersistenceRequired();
			serverLevel.addFreshEntityWithPassengers(nitwitch);
			nitwitch.setVillagerData(this.getVillagerData());
			nitwitch.setGossips((Tag) this.getGossips().store(NbtOps.INSTANCE));

			this.releaseAllPois();
			this.discard();
			ci.cancel();
		}
	}

	@Inject(method = "ageBoundaryReached",
		at = @At("TAIL"),
		cancellable = false
	)
	private void nitwitch$growIntoRaider(CallbackInfo ci) {
		if (this.level() instanceof ServerLevel serverLevel) {
			AABB aABB = this.getBoundingBox().inflate((double) 16.0F, (double) 16.0F, (double) 16.0F);
			List<Villager> test = serverLevel.getEntitiesOfClass(Villager.class, aABB);
			test = test.stream().filter((Villager villager) -> !villager.isBaby()).toList();
			if (test.isEmpty()) {
				List<Raider> list = serverLevel.getEntitiesOfClass(Raider.class, aABB);
				list = list.stream().filter((Raider) -> !(Raider instanceof Ravager)).toList();
				if (!list.isEmpty()) {
					Collections.shuffle(list);
					Raider newRaider = (Raider) list.getFirst().getType().create(serverLevel);
					if (newRaider != null) {
						newRaider.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
						newRaider.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(newRaider.blockPosition()), MobSpawnType.CONVERSION, (SpawnGroupData) null);
						newRaider.setNoAi(this.isNoAi());
						if (this.hasCustomName()) {
							newRaider.setCustomName(this.getCustomName());
							newRaider.setCustomNameVisible(this.isCustomNameVisible());
						}
						newRaider.setPersistenceRequired();
						serverLevel.addFreshEntityWithPassengers(newRaider);

						this.releaseAllPois();
						this.discard();
					}
				} else {
					this.getVillagerData().setProfession(VillagerProfession.NITWIT);
				}
			} else {
				List<Villager> nitwitTest = test.stream().filter((Villager villager) -> !villager.getVillagerData().getProfession().equals(VillagerProfession.NITWIT)).toList();
				if (nitwitTest.isEmpty()) {
					this.getVillagerData().setProfession(VillagerProfession.NITWIT);
				}
			}
		}
	}
}

