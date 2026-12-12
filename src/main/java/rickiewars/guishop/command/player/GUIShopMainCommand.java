package rickiewars.guishop.command.player;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.api.gui.Menu;
import rickiewars.guishop.api.gui.MenuController;
import rickiewars.guishop.api.gui.impl.MinecraftMenuController;
import rickiewars.guishop.api.minecraft.impl.MinecraftCompat;
import rickiewars.guishop.api.minecraft.impl.MinecraftPlayer;
import rickiewars.guishop.command.GuiShopPermission;
import rickiewars.guishop.errors.CommandErrors;
import rickiewars.guishop.shop.gui.SelectShopMenu;

import java.util.List;
import java.util.function.UnaryOperator;

public interface GUIShopMainCommand {
    List<String> ALIASES = List.of("shop", "buy", "trade");

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext commandRegistryAccess, Commands.CommandSelection registrationEnvironment){
        dispatcher.register(buildTree("guishop")
            .then(Commands.literal("help")
                .requires(GuiShopPermission.HELP.require())
                .executes(GUIShopMainCommand::runHelp)));

        // Aliases never take over a command another mod already registered.
        for (String alias : ALIASES) {
            if (dispatcher.getRoot().getChild(alias) == null) dispatcher.register(buildTree(alias));
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildTree(String literal) {
        return Commands.literal(literal)
            .requires(GuiShopPermission.MAIN.require())
            .executes(GUIShopMainCommand::run);
    }

    /// The help page of /guishop.
    private static int runHelp(CommandContext<CommandSourceStack> context) {
        String aboutMsg = """
            GUIShop by Rickiewars is running!
            This project is a fork of the original work by UnsafeDodo.
            Check the GitHub repository for usage:
            """;
        String git = "https://github.com/rickiewars/gui-shop";
        String help = """
            /guishop additem <shopName> <itemName> <itemId> <buyPrice> <sellPrice> [Description] [componentData] [qty1:qt2:...:qt5]
            /guishop removeitem <shopName> <itemName>
            /guishop create <shopName>
            /guishop delete <shopName>
            /guishop list
            /guishop list [shopName]
            /guishop open <shopName>
            /guishop forcesave
            /guishop reload""";

        UnaryOperator<Style> uriStyle = (style) -> style.withClickEvent(MinecraftCompat.clickEventOpenUrl(git));

        context.getSource().sendSuccess(
            () -> Component.literal(aboutMsg).withStyle(ChatFormatting.GREEN).append("\n").append(
                Component.literal(git).setStyle(Style.EMPTY.withUnderlined(true)).withStyle(uriStyle).withStyle(ChatFormatting.BLUE)
            ).append(Component.literal(help).withStyle(ChatFormatting.WHITE)),
            false);

        return 0;
    }

    static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = context.getSource().getPlayer();
        if (player == null) return runHelp(context);

        var shops = GUIShop.shops.stream().filter(
            (shop) -> !shop.getItems().isEmpty()
        ).toList();

        if (shops.isEmpty()) throw CommandErrors.NO_SHOPS_AVAILABLE.create();

        Menu menu = new SelectShopMenu(shops, new MinecraftPlayer(player));
        MenuController controller = new MinecraftMenuController(player);

        var success = controller.open(menu);

        return success ? 0 : -1;
    }
}
