package com.canoestudio.retrofuturelushcave.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.apache.commons.io.IOUtils;

import java.io.InputStream;
import java.util.Arrays;

public final class PackOverrides {

    private PackOverrides() {
    }

    public static boolean replaced(String path) {
        ResourceLocation loc = new ResourceLocation(RetroFutureLushCave.MOD_ID, path);
        IResourcePack own = FMLClientHandler.instance().getResourcePackFor(RetroFutureLushCave.MOD_ID);
        try (IResource r = Minecraft.getMinecraft().getResourceManager().getResource(loc)) {
            if (own == null || r.getResourcePackName().equals(own.getPackName())) {
                return false;
            }
            byte[] loaded = IOUtils.toByteArray(r.getInputStream());
            try (InputStream in = own.getInputStream(loc)) {
                if (Arrays.equals(loaded, IOUtils.toByteArray(in))) {
                    return false;
                }
            }
            RetroFutureLushCave.LOGGER.info("{} comes from the resource pack {}; it is used as the pack has it.", loc, r.getResourcePackName());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
