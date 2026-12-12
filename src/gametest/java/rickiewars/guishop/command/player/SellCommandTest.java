package rickiewars.guishop.command.player;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import eu.pb4.common.economy.api.EconomyAccount;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.api.economy.impl.EconomyCompat;
import rickiewars.guishop.api.minecraft.impl.MinecraftItemStack;
import rickiewars.guishop.command.CommandTestBase;
import rickiewars.guishop.command.GuiShopPermission;
import rickiewars.guishop.command.economy.EconomyCommandTest;
import rickiewars.guishop.shop.Shop;
import rickiewars.guishop.shop.ShopItem;

import java.math.BigInteger;
import java.util.List;

public class SellCommandTest extends CommandTestBase {

    @GameTest
    public void sellHandCreditsAccountAndClearsHeldItem(GameTestHelper context) {
        Shop shop = new Shop("sell_shop", "Sell Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), -1, 20, null, List.of()));
        GUIShop.shops.add(shop);

        ServerPlayer player = mockPlayer(context);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        EconomyAccount account = EconomyCommandTest.creditAccount(context, player);

        dispatch(context, "guishop sell hand", playerSource(player));

        assertTrue(context, EconomyCompat.balance(account).longValueExact() > 0, "expected the account to be credited");
        assertTrue(context, player.getMainHandItem().isEmpty(), "expected the held item to be sold in full");
        context.succeed();
    }

    @GameTest
    public void sellHandTellsThePlayerWhenTheCreditIsRejected(GameTestHelper context) {
        Shop shop = new Shop("sell_shop", "Sell Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), -1, 20, null, List.of()));
        GUIShop.shops.add(shop);

        ServerPlayer player = mockPlayer(context);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        EconomyAccount account = EconomyCommandTest.creditAccount(context, player);
        BigInteger nearLimit = BigInteger.valueOf(Long.MAX_VALUE - 5);
        EconomyCompat.setBalance(account, nearLimit);

        var capture = dispatch(context, "guishop sell hand", playerSource(player));

        assertTrue(context, capture.anyMessageContains("Transaction failed"), "expected a transaction-failed message for the player");
        assertTrue(context, !player.getMainHandItem().isEmpty(), "the held item should not be taken without payment");
        assertValueEqual(context, EconomyCompat.balance(account), nearLimit, "balance after a rejected credit");
        context.succeed();
    }

    @GameTest
    public void sellOpensTheShopMenu(GameTestHelper context) {
        Shop shop = new Shop("stocked_shop", "Stocked Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), 20, 10, null, List.of()));
        GUIShop.shops.add(shop);

        var result = dispatch(context, "guishop sell", playerSource(mockPlayer(context)));

        assertTrue(context, result.success, "expected the command to open the menu");
        assertValueEqual(context, result.result, 0, "command result code");
        context.succeed();
    }

    @GameTest
    public void sellRegistersAnAliasWithTheSameSubcommands(GameTestHelper context) {
        Shop shop = new Shop("stocked_shop", "Stocked Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), 20, 10, null, List.of()));
        GUIShop.shops.add(shop);
        var dispatcher = new CommandDispatcher<CommandSourceStack>();

        SellCommand.register(dispatcher, null, null);

        assertTrue(context, dispatcher.getRoot().getChild("sell").getChild("hand") != null, "'/sell hand' should exist");
        assertTrue(context, dispatch(context, "sell", playerSource(mockPlayer(context))).success, "expected '/sell' to open the menu");
        context.succeed();
    }

    @GameTest
    public void sellRequiresAPlayerToOpenTheMenu(GameTestHelper context) {
        var result = dispatch(context, "guishop sell");

        assertTrue(context, result.anyMessageContains("must specify a player"), "console source should be rejected");
        context.succeed();
    }

    @GameTest
    public void sellAliasDoesNotReplaceCommandsOfOtherMods(GameTestHelper context) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.register(Commands.literal("sell").executes(c -> 1));
        CommandNode<CommandSourceStack> otherModsSell = dispatcher.getRoot().getChild("sell");

        SellCommand.register(dispatcher, null, null);

        assertTrue(context, otherModsSell.getChildren().isEmpty(), "'sell' of the other mod should not get our subcommands merged into it");
        assertTrue(context, dispatcher.getRoot().getChild("guishop").getChild("sell") != null, "'/guishop sell' should still be registered");
        context.succeed();
    }

    @GameTest
    public void sellHandFailsWithEmptyHand(GameTestHelper context) {
        ServerPlayer player = mockPlayer(context);
        EconomyAccount account = EconomyCommandTest.creditAccount(context, player);

        var capture = dispatch(context, "guishop sell hand", playerSource(player));

        assertTrue(context, capture.anyMessageContains("must be holding an item"), "expected an empty-hand message");
        assertValueEqual(context, EconomyCompat.balance(account).longValueExact(), 0L, "balance after an empty-hand attempt");
        context.succeed();
    }

    @GameTest
    public void sellHandFailsWhenHeldItemIsNotSellable(GameTestHelper context) {
        Shop shop = new Shop("sell_shop", "Sell Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), -1, -1, null, List.of()));
        GUIShop.shops.add(shop);

        ServerPlayer player = mockPlayer(context);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        EconomyAccount account = EconomyCommandTest.creditAccount(context, player);

        var capture = dispatch(context, "guishop sell hand", playerSource(player));

        assertTrue(context, capture.anyMessageContains("is not sellable in this shop"), "expected a not-sellable message");
        assertValueEqual(context, EconomyCompat.balance(account).longValueExact(), 0L, "balance after a non-sellable item");
        assertTrue(context, !player.getMainHandItem().isEmpty(), "the held item should be untouched");
        context.succeed();
    }

    @GameTest
    public void sellHandRequiresVanillaPermission(GameTestHelper context) {
        Shop shop = new Shop("sweep_shop", "Sweep Shop");
        shop.getItems().add(new ShopItem("Sword", new MinecraftItemStack(new ItemStack(Items.DIAMOND_SWORD)), -1, 20, null, List.of()));
        GUIShop.shops.add(shop);

        assertVanillaLevel(context, GuiShopPermission.SELL_HAND.defaultLevel(),
            source -> {
                source.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                return dispatch(context, "guishop sell hand", source);
            },
            result -> result.success);
        context.succeed();
    }

    @GameTest
    public void sellHandRequiresFabricPermission(GameTestHelper context) {
        dispatch(context, "guishop sell hand");
        assertPermissionsChecksHaveReceived(context, GuiShopPermission.MAIN, GuiShopPermission.SELL, GuiShopPermission.SELL_HAND);
        context.succeed();
    }

}
