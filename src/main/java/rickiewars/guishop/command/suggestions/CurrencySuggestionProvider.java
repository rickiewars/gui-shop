package rickiewars.guishop.command.suggestions;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import rickiewars.guishop.economy.EconomyUtils;

import java.util.concurrent.CompletableFuture;

//? if >=26.4 {
import net.minecraft.commands.suggestions.SuggestionProviders;
//?}

public final class CurrencySuggestionProvider {
    private CurrencySuggestionProvider() {
    }

    public static SuggestionProvider<CommandSourceStack> create() {
        //? if >=26.4 {
        return SuggestionProviders.serverOnly((server, context, builder) -> suggest(server, builder));
        //?} else {
        /*return (context, builder) -> suggest(context.getSource().getServer(), builder);
        *///?}
    }

    private static CompletableFuture<Suggestions> suggest(MinecraftServer server, SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase();

        EconomyUtils.getCurrencies(server).forEach(currency -> {
            if (currency.id().toString().toLowerCase().startsWith(input)
                    || currency.id().getPath().toLowerCase().startsWith(input)
                    || currency.name().getString().toLowerCase().startsWith(input)
            ){
                builder.suggest(currency.id().toString(), currency.name());
            }
        });
        return builder.buildFuture();
    }
}
