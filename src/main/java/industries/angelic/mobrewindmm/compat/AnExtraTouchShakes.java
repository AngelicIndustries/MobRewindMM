package industries.angelic.mobrewindmm.compat;

import net.minecraft.client.audio.ISound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.anextratouch.AnExtraTouch;
import industries.angelic.anextratouch.Config;
import industries.angelic.anextratouch.handlers.client.camera.ScreenShakeManager;
import industries.angelic.anextratouch.varinstances.configcaches.SoundShakeCache;
import industries.angelic.mobrewindmm.MobRewindMM;

/** Installed on the client only. Let AnExtraTouch apply its distance, intensity and sound occlusion settings. */
public final class AnExtraTouchShakes {

    // Run between AnExtraTouch's normal sound rules and its final Sound Physics adjustment.
    @SubscribeEvent(priority = EventPriority.LOW)
    public void sound(PlaySoundEvent17 event) {
        if (!Config.cameraOverhaulEnabled || !Config.cameraSoundShakesEnabled
            || event.sound == null
            || event.result == null) return;
        ISound sound = event.sound;
        ResourceLocation id = sound.getPositionedSoundLocation();
        if (!MobRewindMM.MODID.equals(id.getResourceDomain()) || sound.getVolume() <= 0) return;
        if (AnExtraTouch.vic != null) {
            SoundShakeCache rules = AnExtraTouch.vic.soundShakes;
            if (rules != null
                && (rules.getSoundShake(id.toString()) != null || rules.getSoundShake(event.name) != null)) return;
        }
        switch (id.getResourcePath()) {
            case "elokosa.night_scream_long" -> shake(sound, 20, 0.02F, 66);
            case "frostmaw.roar" -> shake(sound, 45, 0.03F, 80);
            case "frostmaw.step" -> shake(sound, 20, 0.03F, 10);
            case "frostmaw.slam" -> shake(sound, 30, 0.1F, 20);
            case "wroughtnaut.axe_land" -> shake(sound, 20, .3F, 10);
            case "wroughtnaut.stomp" -> shake(sound, 25, .1F, 20);
            case "wroughtnaut.slam" -> shake(sound, 10, .05F, 10);
        }
    }

    private static void shake(ISound sound, float radius, float magnitude, int ticks) {
        ScreenShakeManager.Slot slot = ScreenShakeManager.createDirect();
        slot.position.set(sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
        slot.radius = radius;
        slot.lengthInSeconds = ticks / 20F;
        // The source multiplies amplitude by 25 degrees. Full trauma defaults to 2.5 degrees.
        slot.trauma = magnitude * 10;
        // Middle axis of the three source oscillations (4 radians/tick), relative to 6 Hz.
        slot.frequency = (float) (4 * 20 / (2 * Math.PI * 6));
    }
}
