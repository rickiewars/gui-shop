package rickiewars.guishop.command.admin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.api.minecraft.ResourceId;
import rickiewars.guishop.api.minecraft.impl.MinecraftCompat;
import rickiewars.guishop.api.minecraft.impl.MinecraftItemStack;
import rickiewars.guishop.command.GuiShopPermission;
import rickiewars.guishop.command.suggestions.CurrencySuggestionProvider;
import rickiewars.guishop.command.suggestions.ShopNameSuggestionProvider;
import rickiewars.guishop.errors.CommandErrors;
import rickiewars.guishop.shop.Shop;
import rickiewars.guishop.shop.ShopItem;

import java.util.List;

public interface GUIShopAddItemCommand {
    static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext commandRegistryAccess, Commands.CommandSelection registrationEnvironment){
        dispatcher.register(Commands.literal("guishop")
            .then(Commands.literal("additem")
                .requires(GuiShopPermission.ADD_ITEM.require())
                .then(Commands.argument("shopName", StringArgument.string())
                    .suggests(ShopNameSuggestionProvider.create())
                    .then(Commands.argument("itemName", StringArgument.string())
                        .then(Commands.argument("item", MinecraftCompat.itemArgument(commandRegistryAccess))
                            .then(Commands.argument("buyItemPrice", LongArgument.longArg())
                                .then(Commands.argument("sellItemPrice", LongArgument.longArg())
                                    .executes(GUIShopAddItemCommand::run)
                                    .then(Commands.argument("currency", IdentifierArgument.id())
                                        .suggests(CurrencySuggestionProvider.create())
                                        .executes(GUIShopAddItemCommand::run)
                                        .then(Commands.argument("description", StringArgument.string())
                                            .executes(GUIShopAddItemCommand::run)
                                        )))))))));
    }

    static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var itemStackArgument = ItemArgument.getItem(context, "item");
        var itemStack = MinecraftCompat.createItemStack(itemStackArgument, 1);

        String shopName = StringArgument.getString(context, "shopName");
        String itemName = StringArgument.getString(context, "itemName");
        long buyItemPrice = normalizePrice(LongArgument.getLong(context, "buyItemPrice"));
        long sellItemPrice = normalizePrice(LongArgument.getLong(context, "sellItemPrice"));

        ResourceId currency = null;
        try {
            Identifier rawCurrency = IdentifierArgument.getId(context, "currency");
            currency = ResourceId.of(rawCurrency.getNamespace(), rawCurrency.getPath());
        } catch (IllegalArgumentException ignored) {}

        String descriptionLine = "";
        try {
            descriptionLine = StringArgument.getString(context, "description");
        } catch (IllegalArgumentException ignored) {}

        Shop foundShop = Shop.findByName(shopName);
        if (foundShop == null) throw CommandErrors.SHOP_NOT_FOUND.create(shopName);

        if (buyItemPrice == -1 && sellItemPrice == -1) throw CommandErrors.BUY_AND_SELL_BOTH_DISABLED.create();

        List<String> description = descriptionLine.isEmpty() ? List.of() : List.of(descriptionLine.split("\\\\"));

        foundShop.getItems().add(new ShopItem(itemName, new MinecraftItemStack(itemStack.copyWithCount(1)), buyItemPrice, sellItemPrice, currency, description));
        GUIShop.shopStore.writeShop(foundShop);
        context.getSource().sendSuccess(() -> Component.literal("Item successfully added").withStyle(ChatFormatting.GREEN), false);

        return 0;
    }

    private static long normalizePrice(long price) {
        return price < 0 ? -1 : price;
    }
}
