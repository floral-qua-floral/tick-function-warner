package com.fqf.tickfunctionwarner;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.execution.UnboundEntryAction;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.commands.functions.PlainTextFunction;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class TickFunctionWarner implements ModInitializer {
	public static final String MOD_ID = "tick-function-warner";
	public static final String RESOURCE_ID = "tickfunctionwarner";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final ResourceLocation AUTHORIZED_FUNCTIONS_TAG = id("authorized_for_tick", true);
	public static final ResourceLocation BANNED_FUNCTIONS_TAG = id("banned_from_tick", true);
	public static Collection<CommandFunction<CommandSourceStack>> unauthorizedTickFunctions = ImmutableSet.of();

	private static final DynamicCommandExceptionType ERROR_UNKNOWN_FUNCTION = new DynamicCommandExceptionType(
			object -> Component.translatableEscape("arguments.function.unknown", object)
	);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Hello Fabric world!");

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> notify(Set.of(handler.player)));

		CommandRegistrationCallback.EVENT.register((commandDispatcher, commandBuildContext, commandSelection) ->
				commandDispatcher.register(Commands.literal("viewfunction")
						.requires(commandSourceStack -> commandSourceStack.hasPermission(2) || commandSourceStack.getServer().isSingleplayer())
						.then(Commands.argument("function", ResourceLocationArgument.id())
								.suggests((context, builder) -> {
									ServerFunctionManager manager = context.getSource().getServer().getFunctions();

									ImmutableSet.Builder<ResourceLocation> examinableFunctions = ImmutableSet.builder();
									for(ResourceLocation functionName : manager.getFunctionNames())
										if(manager.get(functionName).orElse(null) instanceof PlainTextFunction<CommandSourceStack>)
											examinableFunctions.add(functionName);

									return SharedSuggestionProvider.suggestResource(examinableFunctions.build(), builder);
								})
								.executes(context -> {
									ResourceLocation functionId = ResourceLocationArgument.getId(context, "function");
									ServerFunctionManager manager = context.getSource().getServer().getFunctions();

									Optional<CommandFunction<CommandSourceStack>> function = manager.get(functionId);
									if(function.isPresent() && function.get() instanceof PlainTextFunction<CommandSourceStack> plainTextFunction) {
										MutableComponent result = Component.empty();

										result.append(Component.translatable("tick-function-warner.command.result", functionId.toString())
												.withStyle(ChatFormatting.BOLD));

										for(UnboundEntryAction<CommandSourceStack> entry : plainTextFunction.entries()) {
											result.append(Component.literal("\n    /").withStyle(ChatFormatting.GOLD));

											String string = entry.toString();
											if(string.startsWith("/")) string = string.substring(1);

											if(string.contains("function ")) {
												boolean substringIsFunctionId = false;
												String prefix = "";
												for(String substring : string.split(" ")) {
													result.append(Component.literal(prefix).withStyle(ChatFormatting.GRAY));
													prefix = " ";

													MutableComponent word = Component.literal(substring);
													if(substringIsFunctionId) {
														substringIsFunctionId = false;
														word.withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.UNDERLINE);
														word.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("tick-function-warner.warning.hover"))));
														word.withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/viewfunction " + substring)));
													}
													else {
														substringIsFunctionId = substring.equals("function");
														word.withStyle(ChatFormatting.GRAY);
													}
													result.append(word);
												}
											}
											else result.append(Component.literal(string).withStyle(ChatFormatting.GRAY));
										}

										context.getSource().sendSuccess(() -> result, true);
										return 1;
									}
									else throw ERROR_UNKNOWN_FUNCTION.create(functionId);
								})
						)
				)
		);
	}

	public static ResourceLocation id(String path, boolean isResource) {
		return ResourceLocation.fromNamespaceAndPath(isResource ? RESOURCE_ID : MOD_ID, path);
	}

	public static List<CommandFunction<CommandSourceStack>> processTickingFunctionsList(
			ServerFunctionManager manager,
			List<CommandFunction<CommandSourceStack>> original
	) {
		Collection<ResourceLocation> bannedTickFunctions = manager.getTag(TickFunctionWarner.BANNED_FUNCTIONS_TAG)
				.stream().map(CommandFunction::id)
				.collect(Collectors.toUnmodifiableSet());
		Collection<ResourceLocation> authorizedTickFunctions = manager.getTag(TickFunctionWarner.AUTHORIZED_FUNCTIONS_TAG)
				.stream().map(CommandFunction::id)
				.collect(Collectors.toUnmodifiableSet());

		ImmutableList.Builder<CommandFunction<CommandSourceStack>> filteredTickingBuilder = ImmutableList.builderWithExpectedSize(
				Math.max(0, original.size() - bannedTickFunctions.size()));
		ImmutableSet.Builder<CommandFunction<CommandSourceStack>> unauthorizedBuilder = ImmutableSet.builderWithExpectedSize(
				Math.max(0, original.size() - authorizedTickFunctions.size()));

		StringBuilder bannedFunctionsInfo = new StringBuilder("Successfully apprehended criminells:");
		StringBuilder unauthorizedFunctionsWarning = new StringBuilder("Found unauthorized tick functions:");

		for(CommandFunction<CommandSourceStack> tickingFunction : original) {
			if(bannedTickFunctions.contains(tickingFunction.id())) {
				bannedFunctionsInfo.append("\n\t* ").append(tickingFunction.id());
				continue;
			}

			if(!authorizedTickFunctions.contains(tickingFunction.id())) {
				unauthorizedBuilder.add(tickingFunction);
				unauthorizedFunctionsWarning.append("\n\t* ").append(tickingFunction.id());
			}

			filteredTickingBuilder.add(tickingFunction);
		}

		TickFunctionWarner.unauthorizedTickFunctions = unauthorizedBuilder.build();
		List<CommandFunction<CommandSourceStack>> filteredList = filteredTickingBuilder.build();

		int deltaSize = original.size() - filteredList.size();
		if(deltaSize > 0)
			TickFunctionWarner.LOGGER.info(bannedFunctionsInfo.toString());

		if(deltaSize != bannedTickFunctions.size()) {
			StringBuilder notCaughtWarning = new StringBuilder("The following functions are included in ")
					.append(TickFunctionWarner.BANNED_FUNCTIONS_TAG).append(", but aren't in #minecraft:tick anyways:");

			for(ResourceLocation bannedTickFunction : bannedTickFunctions)
				notCaughtWarning.append("\n\t* ").append(bannedTickFunction);

			TickFunctionWarner.LOGGER.warn(notCaughtWarning.toString());
		}

		if(TickFunctionWarner.unauthorizedTickFunctions.isEmpty())
			TickFunctionWarner.LOGGER.info("No unauthorized functions running every tick :) yay!");
		else
			TickFunctionWarner.LOGGER.warn(unauthorizedFunctionsWarning.toString());

		return filteredList;
	}

	public static void notify(Iterable<ServerPlayer> players) {
		if(unauthorizedTickFunctions.isEmpty()) return;

		MutableComponent warning = Component.translatable("tick-function-warner.warning.first");
		for(CommandFunction<CommandSourceStack> function : unauthorizedTickFunctions) {
			MutableComponent asComponent = Component.literal(function.id().toString());
			asComponent.withStyle(ChatFormatting.UNDERLINE);
			asComponent.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("tick-function-warner.warning.hover"))));
			asComponent.withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/viewfunction " + function.id())));
			warning.append("\n    * ").append(asComponent);
		}
		warning.append("\n").append(Component.translatable("tick-function-warner.warning.second",
				AUTHORIZED_FUNCTIONS_TAG.toString(), BANNED_FUNCTIONS_TAG.toString()));

		players.forEach(player -> player.sendSystemMessage(warning));
	}
}
