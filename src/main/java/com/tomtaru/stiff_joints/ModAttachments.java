package com.tomtaru.stiff_joints;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TmtSJMain.MODID);

    // Saved with the player; copyOnDeath keeps your condition after respawning.
    public static final Supplier<AttachmentType<FlareData>> FLARE_DATA = ATTACHMENT_TYPES.register(
            "flare_data",
            () -> AttachmentType.builder(FlareData::new)
                    .serialize(FlareData.CODEC)
                    .copyOnDeath()
                    .build());

    // Not serialized on purpose: jump strain is short-lived and resets on death or relog.
    public static final Supplier<AttachmentType<JumpStrain>> JUMP_STRAIN = ATTACHMENT_TYPES.register(
            "jump_strain",
            () -> AttachmentType.builder(JumpStrain::new).build());
}