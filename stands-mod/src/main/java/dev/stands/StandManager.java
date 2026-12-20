package dev.stands;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** All stand behavior (server side). Tweak the constants below to rebalance. */
public final class StandManager {
	/** Entity tags are saved with the player, so owning a stand survives restarts with no save code. */
	private static final String TAG = "stands_user";

	// ---- tuning ----
	private static final float PUNCH_DAMAGE = 8.0f;          // 4 hearts, ONE punch per click
	private static final int PUNCH_COOLDOWN = 8;             // ticks between stand punches
	private static final int THROW_COOLDOWN = 100;           // 5 seconds
	private static final double THROW_SPEED = 5.0;           // ~50 blocks at 25 degrees
	private static final double THROW_ELEVATION_DEG = 25.0;
	private static final int TIMESTOP_DURATION = 100;        // 5 seconds
	private static final int TIMESTOP_COOLDOWN = 400;        // 20 seconds
	private static final double TIMESTOP_RADIUS = 64.0;

	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final Map<UUID, SoundSettingsPayload> SOUNDS = new HashMap<>();
	private static @Nullable Timestop timestop;

	private static final class State {
		StandEntity stand;
		boolean out;
		int punchAnim;
		int punchCooldown;
		int throwAnim;
		long throwReadyAt;
		boolean thrown;
		int thrownTicks;
		long timestopReadyAt;
	}

	private static final class Frozen {
		Entity entity;
		Vec3 pos;
		boolean hadNoAi;
		boolean hadNoGravity;
	}

	private static final class Timestop {
		UUID owner;
		int ticksLeft;
		final List<Frozen> frozen = new ArrayList<>();
		final Set<UUID> frozenPlayers = new HashSet<>();
	}

	private StandManager() {}

	// ---------- ownership ----------
	public static boolean hasStand(Player p) { return p.getTags().contains(TAG); }
	public static void grant(ServerPlayer p) { p.addTag(TAG); }

	public static boolean isFrozen(Player p) {
		return timestop != null && timestop.frozenPlayers.contains(p.getUUID());
	}

	private static @Nullable State activeState(ServerPlayer p) {
		if (!hasStand(p) || isFrozen(p)) return null;
		State s = STATES.get(p.getUUID());
		return (s != null && s.out) ? s : null;
	}

	// ---------- sounds ----------
	public static void setSounds(ServerPlayer p, SoundSettingsPayload s) {
		SOUNDS.put(p.getUUID(), new SoundSettingsPayload(clip(s.punch()), clip(s.throwSound()), clip(s.timestop())));
	}

	private static String clip(String s) {
		return s.length() > 128 ? s.substring(0, 128) : s;
	}

	private static SoundSettingsPayload sounds(ServerPlayer p) {
		return SOUNDS.getOrDefault(p.getUUID(), SoundSettingsPayload.defaults());
	}

	private static void play(ServerLevel level, Entity at, String id, String fallback, float volume, float pitch) {
		SoundEvent event;
		try {
			event = SoundEvent.createVariableRangeEvent(Identifier.parse(id));
		} catch (RuntimeException e) {
			event = SoundEvent.createVariableRangeEvent(Identifier.parse(fallback));
		}
		level.playSound(null, at.blockPosition(), event, SoundSource.PLAYERS, volume, pitch);
	}

	// ---------- summon ----------
	public static void toggle(ServerPlayer p) {
		if (!hasStand(p) || isFrozen(p)) return;
		State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
		s.out = !s.out;
		if (!s.out) despawn(s);
		p.level().playSound(null, p.blockPosition(),
				s.out ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.AMETHYST_BLOCK_BREAK,
				SoundSource.PLAYERS, 1f, s.out ? 1.2f : 0.8f);
	}

	public static void remove(ServerPlayer p) {
		State s = STATES.remove(p.getUUID());
		if (s != null) despawn(s);
		SOUNDS.remove(p.getUUID());
	}

	// ---------- single punch ----------
	/** Left click on a mob/player with the stand out (empty hand, sword or axe): ONE stand punch. Breaking blocks is never affected. */
	public static InteractionResult onAttack(Player player, Level level, InteractionHand hand,
			Entity target, @Nullable EntityHitResult hit) {
		if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
		if (isFrozen(sp)) return InteractionResult.FAIL;
		State s = activeState(sp);
		if (s == null || !(target instanceof LivingEntity living) || target instanceof StandEntity
				|| !canStandPunch(sp) || s.punchCooldown > 0) {
			return InteractionResult.PASS;
		}
		ServerLevel sl = (ServerLevel) sp.level();
		s.punchCooldown = PUNCH_COOLDOWN;
		s.punchAnim = 5;
		living.invulnerableTime = 0;
		living.hurtServer(sl, sl.damageSources().playerAttack(sp), PUNCH_DAMAGE);
		double yaw = Math.toRadians(sp.getYRot());
		living.knockback(1.0, Math.sin(yaw), -Math.cos(yaw));
		sl.sendParticles(ParticleTypes.CRIT, living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(),
				8, 0.25, 0.25, 0.25, 0.2);
		play(sl, living, sounds(sp).punch(), SoundSettingsPayload.DEFAULT_PUNCH, 1.0f, 1.0f);
		return InteractionResult.FAIL; // cancel vanilla fist so it is exactly one hit
	}

	/** Empty hand, a sword or an axe all trigger the stand punch. Other items (pickaxe, food...) stay vanilla. */
	private static boolean canStandPunch(ServerPlayer p) {
		var held = p.getMainHandItem();
		return held.isEmpty() || held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES);
	}

	// ---------- throw ----------
	public static void throwOwner(ServerPlayer p) {
		State s = activeState(p);
		if (s == null) return;
		ServerLevel level = (ServerLevel) p.level();
		long now = level.getGameTime();
		if (now < s.throwReadyAt) {
			double secs = (s.throwReadyAt - now) / 20.0;
			p.sendSystemMessage(Component.literal(String.format("Throw ready in %.1fs", secs)), true);
			return;
		}
		s.throwReadyAt = now + THROW_COOLDOWN;
		double yaw = Math.toRadians(p.getYRot());
		double el = Math.toRadians(THROW_ELEVATION_DEG);
		double h = Math.cos(el) * THROW_SPEED;
		p.setDeltaMovement(-Math.sin(yaw) * h, Math.sin(el) * THROW_SPEED, Math.cos(yaw) * h);
		p.hurtMarked = true; // tells the client about the new velocity
		p.resetFallDistance();
		s.thrown = true;
		s.thrownTicks = 0;
		s.throwAnim = 8;
		level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 15, 0.4, 0.1, 0.4, 0.05);
		play(level, p, sounds(p).throwSound(), SoundSettingsPayload.DEFAULT_THROW, 1.0f, 1.0f);
	}

	// ---------- time stop ----------
	public static void startTimestop(ServerPlayer owner) {
		State s = activeState(owner);
		if (s == null || timestop != null) return;
		ServerLevel level = (ServerLevel) owner.level();
		long now = level.getGameTime();
		if (now < s.timestopReadyAt) {
			p(owner, String.format("Time stop ready in %.0fs", (s.timestopReadyAt - now) / 20.0));
			return;
		}
		s.timestopReadyAt = now + TIMESTOP_COOLDOWN + TIMESTOP_DURATION;

		Timestop ts = new Timestop();
		ts.owner = owner.getUUID();
		ts.ticksLeft = TIMESTOP_DURATION;
		List<Entity> nearby = level.getEntities(owner, owner.getBoundingBox().inflate(TIMESTOP_RADIUS), e -> true);
		for (Entity e : nearby) {
			if (e instanceof StandEntity || e.isSpectator()) continue;
			Frozen f = new Frozen();
			f.entity = e;
			f.pos = e.position();
			f.hadNoGravity = e.isNoGravity();
			e.setNoGravity(true);
			if (e instanceof Mob m) {
				f.hadNoAi = m.isNoAi();
				m.setNoAi(true);
			}
			if (e instanceof ServerPlayer sp) ts.frozenPlayers.add(sp.getUUID());
			ts.frozen.add(f);
		}
		timestop = ts;
		p(owner, "Star Platinum: The World!");
		play(level, owner, sounds(owner).timestop(), SoundSettingsPayload.DEFAULT_TIMESTOP, 1.5f, 0.7f);
	}

	private static void p(ServerPlayer player, String msg) {
		player.sendSystemMessage(Component.literal(msg), true);
	}

	private static void endTimestop(MinecraftServer server) {
		Timestop ts = timestop;
		timestop = null;
		if (ts == null) return;
		for (Frozen f : ts.frozen) {
			if (f.entity.isRemoved()) continue;
			f.entity.setNoGravity(f.hadNoGravity);
			if (f.entity instanceof Mob m) m.setNoAi(f.hadNoAi);
		}
		ServerPlayer owner = server.getPlayerList().getPlayer(ts.owner);
		if (owner != null) {
			p(owner, "Time moves again.");
			play((ServerLevel) owner.level(), owner, sounds(owner).timestop(), SoundSettingsPayload.DEFAULT_TIMESTOP, 1.5f, 1.4f);
		}
	}

	private static void tickTimestop(MinecraftServer server) {
		Timestop ts = timestop;
		if (ts == null) return;
		for (Frozen f : ts.frozen) {
			Entity e = f.entity;
			if (e.isRemoved()) continue;
			e.setDeltaMovement(Vec3.ZERO);
			if (e instanceof ServerPlayer sp) {
				if (sp.position().distanceToSqr(f.pos) > 0.0025 && sp.level() instanceof ServerLevel sl) {
					sp.teleport(new TeleportTransition(sl, f.pos, Vec3.ZERO, sp.getYRot(), sp.getXRot(), TeleportTransition.DO_NOTHING));
				}
			} else if (e.position().distanceToSqr(f.pos) > 1.0E-6) {
				e.setPos(f.pos.x, f.pos.y, f.pos.z);
			}
		}
		if (--ts.ticksLeft <= 0) endTimestop(server);
	}

	// ---------- per tick ----------
	public static void tick(MinecraftServer server) {
		tickTimestop(server);
		Iterator<Map.Entry<UUID, State>> it = STATES.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, State> e = it.next();
			State s = e.getValue();
			ServerPlayer owner = server.getPlayerList().getPlayer(e.getKey());
			if (owner == null) { despawn(s); it.remove(); continue; }

			if (s.thrown) { // no fall damage after being thrown
				owner.resetFallDistance();
				if (++s.thrownTicks > 200 || (s.thrownTicks > 6 && owner.onGround())) s.thrown = false;
			}
			if (!s.out) continue;

			ServerLevel level = (ServerLevel) owner.level();
			if (s.stand == null || s.stand.isRemoved() || s.stand.level() != level) {
				despawn(s);
				s.stand = spawn(level);
			}
			if (s.stand == null) continue;
			if (s.punchCooldown > 0) s.punchCooldown--;

			double yaw = Math.toRadians(owner.getYRot());
			Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			Vec3 pos;
			if (s.punchAnim > 0) {
				s.punchAnim--;
				pos = owner.position().add(forward.scale(1.3)).add(right.scale(0.2));
			} else if (s.throwAnim > 0) {
				s.throwAnim--;
				pos = owner.position().add(forward.scale(-0.3)).add(0, -0.3, 0);
			} else {
				double bob = Math.sin(owner.tickCount / 10.0) * 0.08;
				pos = owner.position().add(forward.scale(-0.9)).add(right.scale(0.8)).add(0, 0.1 + bob, 0);
			}
			s.stand.setYRot(owner.getYRot());
			s.stand.setPos(pos.x, pos.y, pos.z);
		}
	}

	private static @Nullable StandEntity spawn(ServerLevel level) {
		StandEntity stand = StandsMod.STAND_ENTITY.create(level, EntitySpawnReason.LOAD);
		if (stand == null) return null;
		stand.dress();
		level.addFreshEntity(stand);
		return stand;
	}

	private static void despawn(State s) {
		if (s.stand != null && !s.stand.isRemoved()) s.stand.discard();
		s.stand = null;
	}
}
