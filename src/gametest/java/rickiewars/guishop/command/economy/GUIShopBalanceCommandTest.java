package rickiewars.guishop.command.economy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.command.GuiShopPermission;

public class GUIShopBalanceCommandTest extends EconomyCommandTest {

    @GameTest
    public void balanceShowsAllCurrencyBalances(GameTestHelper context) {
        ServerPlayer player = mockPlayer(context);

        var capture = dispatch(context, "guishop balance", playerSource(player));

        assertTrue(context, capture.anyMessageContains("Balance for Credits: $0.00"), "expected the credit balance to be listed");
        context.succeed();
    }

    @GameTest
    public void balanceCanBeShownThroughTheBalanceAndMoneyAliases(GameTestHelper context) {
        for (String alias : GUIShopBalanceCommand.ALIASES) {
            var capture = dispatch(context, alias, playerSource(mockPlayer(context)));

            assertTrue(context, capture.anyMessageContains("Balance for Credits: $0.00"), "expected '/" + alias + "' to list the credit balance");
        }
        context.succeed();
    }

    @GameTest
    public void balanceAliasesDoNotReplaceCommandsOfOtherMods(GameTestHelper context) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.register(Commands.literal("money").executes(c -> 1));
        CommandNode<CommandSourceStack> otherModsMoney = dispatcher.getRoot().getChild("money");

        GUIShopBalanceCommand.register(dispatcher, null, null);

        assertTrue(context, otherModsMoney.getChildren().isEmpty(), "'money' of the other mod should not get our subcommands merged into it");
        assertTrue(context, dispatcher.getRoot().getChild("balance") != null, "'balance' should be registered");
        context.succeed();
    }

    @GameTest
    public void configuredBalanceAliasIsRegisteredWhenFree(GameTestHelper context) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();

        withConfiguredAlias("/bal", () -> GUIShopBalanceCommand.register(dispatcher, null, null));

        assertTrue(context, dispatcher.getRoot().getChild("bal") != null, "the configured alias should be registered, without its slash");
        context.succeed();
    }

    @GameTest
    public void configuredBalanceAliasDoesNotReplaceCommandsOfOtherMods(GameTestHelper context) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.register(Commands.literal("bal").executes(c -> 1));
        CommandNode<CommandSourceStack> otherModsBal = dispatcher.getRoot().getChild("bal");

        withConfiguredAlias("bal", () -> GUIShopBalanceCommand.register(dispatcher, null, null));

        assertTrue(context, otherModsBal.getChildren().isEmpty(), "'bal' of the other mod should not get our subcommands merged into it");
        context.succeed();
    }

    @GameTest
    public void balanceRequiresAPlayerSource(GameTestHelper context) {
        var capture = dispatch(context, "guishop balance");

        assertTrue(context, capture.anyMessageContains("must specify a player"), "console source should be rejected");
        context.succeed();
    }

    @GameTest
    public void balanceForSpecificCurrencyShowsBalance(GameTestHelper context) {
        ServerPlayer player = mockPlayer(context);

        var capture = dispatch(context, "guishop balance guishop:credit", playerSource(player));

        assertTrue(context, capture.anyMessageContains("Balance for Credits: $0.00"), "expected the credit balance to be shown");
        context.succeed();
    }

    @GameTest
    public void balanceForUnknownCurrencyReportsError(GameTestHelper context) {
        ServerPlayer player = mockPlayer(context);

        var capture = dispatch(context, "guishop balance guishop:ghost_currency", playerSource(player));

        assertTrue(context, capture.anyMessageContains("does not exist"), "expected a currency-not-found message");
        context.succeed();
    }

    @GameTest
    public void balanceRequiresVanillaPermission(GameTestHelper context) {
        assertVanillaLevel(context, GuiShopPermission.BALANCE.defaultLevel(),
            source -> dispatch(context, "guishop balance", source),
            result -> result.anyMessageContains("Balance for"));
        context.succeed();
    }

    @GameTest
    public void balanceRequiresFabricPermission(GameTestHelper context) {
        dispatch(context, "guishop balance");
        assertPermissionsChecksHaveReceived(context, GuiShopPermission.MAIN, GuiShopPermission.BALANCE);
        context.succeed();
    }

    private static void withConfiguredAlias(String alias, Runnable action) {
        String original = GUIShop.config.command.alias;
        GUIShop.config.command.alias = alias;
        try {
            action.run();
        } finally {
            GUIShop.config.command.alias = original;
        }
    }
}
