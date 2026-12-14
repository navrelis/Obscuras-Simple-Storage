package com.obscura.storage.compat.vivecraft;

import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.VRState;

import net.minecraft.world.phys.HitResult;

import com.obscura.storage.platform.services.IVrIntegration;

public class ViveCraftHelper implements IVrIntegration {
	@Override
	public HitResult rayTrace(double maxDist, boolean hitFluids) {
		if (VRState.VR_RUNNING) {
			ClientDataHolderVR holder = ClientDataHolderVR.getInstance();
			if (holder.vrPlayer != null && holder.vrPlayer.vrdata_world_render != null && !holder.vrSettings.seated) {
				return holder.vrPlayer.rayTraceBlocksVR(holder.vrPlayer.vrdata_world_render, 0, maxDist, hitFluids);
			}
		}
		return null;
	}
}
