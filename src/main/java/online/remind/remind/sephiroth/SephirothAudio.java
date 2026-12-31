package online.remind.remind.sephiroth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import java.util.zip.CRC32;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import online.remind.remind.client.sound.ModSoundsRM;
import online.remind.remind.config.ClientConfigRM;
import online.remind.remind.config.ClientConfigRM.SephirothTheme;

@EventBusSubscriber(modid="kkremind", value=Dist.CLIENT)
public final class SephirothAudio {
    private static Sephiroth boss;
    private static int state, retry, lastSignal;

    private static void say(ResourceLocation line) {
        if (boss.isSilent()) return;
        var sounds = Minecraft.getInstance().getSoundManager();
        if (voice != null) sounds.stop(voice);
        voice = new SimpleSoundInstance(line, SoundSource.HOSTILE, 1, 1,
                SoundInstance.createUnseededRandom(), false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        sounds.play(voice);
    }

    private static void battleVoice() {
        var sounds = Minecraft.getInstance().getSoundManager();
        boolean english = ClientConfigRM.englishDuelCalls.get();
        if (state != boss.audioState()) {
            state = boss.audioState();
            // Let short calls finish across natural transitions, but stop on interruption.
            if (boss.move() == Sephiroth.Move.STUN || boss.move() == Sephiroth.Move.PARRY) {
                if (voice != null) sounds.stop(voice);
                voice = null;
            }
            ResourceLocation line = switch (boss.move()) {
                case FLASH -> english ? ModSoundsRM.SWIFT_STRIKE_EN.get().getLocation() : null;
                case FIRE -> SephirothContent.voice("at05");
                case FLARE, LARGE -> SephirothContent.voice("at07");
                case METEOR -> SephirothContent.voice("at10");
                case PHASE -> SephirothContent.voice("at12");
                case ANGEL -> (english ? ModSoundsRM.HEARTLESS_ANGEL_EN
                        : ModSoundsRM.HEARTLESS_ANGEL).get().getLocation();
                default -> null;
            };
            if (line != null && boss.elapsed() < 10) say(line);
        }
        int signal = boss.voiceSignal();
        if (signal == lastSignal) return;
        lastSignal = signal;
        switch (Sephiroth.Cue.values()[signal & 255]) {
            case MELEE, HURT -> {
                if (voice == null || !sounds.isActive(voice)) {
                    say(SephirothContent.voice((signal & 255) == Sephiroth.Cue.MELEE.ordinal()
                            ? "melee" : "hurt"));
                }
            }
            case FLASH -> {
                if (!english && boss.move() == Sephiroth.Move.FLASH)
                    say(ModSoundsRM.SWIFT_STRIKE.get().getLocation());
            }
            case FALL -> {
                if (boss.move() == Sephiroth.Move.METEOR) say(SephirothContent.voice("at13"));
            }
            default -> {}
        }
    }
    private static Theme theme;
    private static SoundInstance voice;

    @SubscribeEvent public static void music(SelectMusicEvent event) {
        if (theme != null && Minecraft.getInstance().getSoundManager().isActive(theme))
            event.overrideMusic(null);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var sounds = mc.getSoundManager();
        if (boss != null && (mc.player == null || boss.level() != mc.level ||
                boss.isRemoved() || !boss.dueling(mc.player))) {
            if (voice != null) sounds.stop(voice);
            if (theme != null) theme.ending = true;
            boss = null;
            voice = null;
            retry = 0;
        }
        if (theme != null && theme.ending && !sounds.isActive(theme)) theme = null;
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        if (boss == null) {
            if (mc.player.tickCount % 5 != 0) return;
            for (var candidate : mc.level.getEntitiesOfClass(Sephiroth.class,
                    mc.player.getBoundingBox().inflate(64))) {
                if (candidate.dueling(mc.player)) {
                    boss = candidate;
                    state = ~boss.audioState();
                    lastSignal = boss.voiceSignal();
                    break;
                }
            }
            if (boss == null) return;
        }
        battleVoice();

        var choice = ClientConfigRM.sephirothTheme.get();
        if (theme != null && (choice != theme.choice || theme.ending)) {
            sounds.stop(theme);
            theme = null;
            retry = 0;
        }
        if (retry > 0) retry--;
        if (choice == SephirothTheme.OFF || mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) return;
        if (retry == 0 && (theme == null || !sounds.isActive(theme))) {
            theme = new Theme(choice);
            sounds.play(theme);
            retry = 40;
        }
    }

    private static final class Theme extends AbstractTickableSoundInstance {
        final SephirothTheme choice;
        boolean ending;

        Theme(SephirothTheme choice) {
            super((choice == SephirothTheme.KH1 ? ModSoundsRM.Record_One_Winged_Angel_KH1
                    : ModSoundsRM.Record_One_Winged_Angel_KH2).get(), SoundSource.MUSIC,
                    SoundInstance.createUnseededRandom());
            this.choice = choice;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = .04f;
        }

        @Override public void tick() {
            boolean speaking = voice != null && Minecraft.getInstance().getSoundManager().isActive(voice);
            float target = ending ? 0 : speaking ? .24f : .64f;
            volume += Math.clamp(target - volume, ending ? -.032f : -.10f, .03f);
            if (ending && volume <= .001f) stop();
        }

        @Override public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean loop) {
            var resources = Minecraft.getInstance().getResourceManager();
            return CompletableFuture.supplyAsync(() -> {
                try (var in = resources.open(sound.getPath())) {
                    byte[] bytes = in.readAllBytes();
                    CRC32 crc = new CRC32();
                    crc.update(bytes);
                    boolean first = choice == SephirothTheme.KH1;
                    if (crc.getValue() != (first ? 2194335696L : 3446506521L)) return null;
                    return new DuelStream(bytes, first ? DuelStream.KH1 : DuelStream.KH2);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }, Util.backgroundExecutor()).thenCompose(stream -> stream == null
                    ? library.getStream(sound.getPath(), true) : CompletableFuture.completedFuture(stream));
        }
    }
}
