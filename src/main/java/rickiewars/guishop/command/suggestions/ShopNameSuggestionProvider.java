package rickiewars.guishop.command.suggestions;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.shop.Shop;

import java.util.concurrent.CompletableFuture;

//? if >=26.4 {
import net.minecraft.commands.suggestions.SuggestionProviders;
//?}

public final class ShopNameSuggestionProvider {
    private ShopNameSuggestionProvider() {
    }

    public static SuggestionProvider<CommandSourceStack> create() {
        //? if >=26.4 {
        return SuggestionProviders.serverOnly((server, context, builder) -> suggest(builder));
        //?} else {
        /*return (context, builder) -> suggest(builder);
        *///?}
    }

    private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase();
        for (Shop shop : GUIShop.shops) {
            if (shop.getDisplayName().toLowerCase().startsWith(input)) {
                builder.suggest(shop.getDisplayName(), Component.nullToEmpty(
                    shop.getItems().size() + " items (" + shop.getDefaultCurrencyId() + ")"
                ));
            }
        }
        return builder.buildFuture();
    }
}
