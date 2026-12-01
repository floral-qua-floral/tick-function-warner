package com.fqf.tickfunctionwarner.mixin;

import com.fqf.tickfunctionwarner.TickFunctionWarner;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerFunctionManager.class)
public abstract class ServerFunctionManagerMixin {
	@Shadow @Final private MinecraftServer server;

	@WrapOperation(
			method = "postReload",
			at = @At(
					value = "FIELD",
					opcode = Opcodes.PUTFIELD,
					target = "Lnet/minecraft/server/ServerFunctionManager;ticking:Ljava/util/List;"
			)
	)
	private void processTickingFunctionsList(ServerFunctionManager instance, List<CommandFunction<CommandSourceStack>> value, Operation<Void> original) {
		// Now actually set the ticking functions list to the filtered one pretty pleasies :3
		original.call(instance, TickFunctionWarner.processTickingFunctionsList(instance, value));
	}

	@Inject(
			method = "tick",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/ServerFunctionManager;postReload:Z",
					opcode = Opcodes.PUTFIELD
			)
	)
	private void afterExecuteLoadFunctions(CallbackInfo ci) {
		TickFunctionWarner.notify(PlayerLookup.all(this.server));
	}
}
