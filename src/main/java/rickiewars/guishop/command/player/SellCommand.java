package rickiewars.guishop.command.player;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.item.ItemStack;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.api.minecraft.IItemStack;
import rickiewars.guishop.api.minecraft.IPlayer;
import rickiewars.guishop.api.minecraft.impl.MinecraftItemStack;
import rickiewars.guishop.api.minecraft.impl.MinecraftPlayer;
import rickiewars.guishop.command.GuiShopPermission;
import rickiewars.guishop.economy.Transaction;
import rickiewars.guishop.errors.CommandErrors;
import rickiewars.guishop.shop.Shop;
import rickiewars.guishop.shop.ShopItem;

public interface SellCommand {
	static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext commandRegistryAccess, Commands.CommandSelection registrationEnvironment) {
		dispatcher.register(Commands.literal("sell")
				.requires(GuiShopPermission.SELL.require())
				.then(Commands.literal("hand")
						.requires(GuiShopPermission.SELL_HAND.require())
						.executes(SellCommand::sellHand))
		);
	}

	private static int sellHand(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		var mcPlayer = context.getSource().getPlayer();
		if (mcPlayer == null) throw CommandErrors.NEED_PLAYER.create();

		IPlayer player = new MinecraftPlayer(mcPlayer);
        IItemStack heldItem = player.getMainHandStack();
        ItemStack itemStack = ((MinecraftItemStack) heldItem).stack();

		if (itemStack.isEmpty()) throw CommandErrors.HAND_EMPTY.create();

		for (Shop shop : GUIShop.shops) {
			for (ShopItem shopItem : shop.getItems()) {
				if (shopItem.resembles(heldItem) && shopItem.sellPrice() >= 0) {
					Transaction tx = new Transaction(player, shop);
					try {
						ItemStack returnedStack = tx.sellFromItemStack(itemStack, itemStack.getCount());
						player.setMainHandStack(new MinecraftItemStack(returnedStack));
					} catch (IllegalStateException e) {
						throw CommandErrors.TRANSACTION_FAILED.create(e.getMessage());
					}
					return 0;
				}
			}
		}

		throw CommandErrors.ITEM_NOT_SELLABLE.create();
	}
}
