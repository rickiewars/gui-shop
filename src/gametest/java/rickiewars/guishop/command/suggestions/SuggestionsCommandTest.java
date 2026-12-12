package rickiewars.guishop.command.suggestions;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import rickiewars.guishop.command.CommandTestBase;

import java.util.List;

//? if >=26.4 {
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import org.jspecify.annotations.NonNull;
//?} else {
/*import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
*///?}

/**
 * Base for {@code SuggestionProvider} game tests: parses a partial command as an operator-level
 * source and asks the server for completions at the end of it, exactly like a client's tab-complete.
 */
abstract class SuggestionsCommandTest extends CommandTestBase {

    static List<String> suggestionsFor(GameTestHelper context, String partialCommand) {
        MinecraftServer server = context.getLevel().getServer();

        //? if >=26.4 {
        var source = new OperatorSuggestionContext(mockPlayer(context));
        Suggestions suggestions = server.getCommands().suggestionBox().parse(partialCommand, source).computeSuggestions().join();
        //?} else {
        /*CommandSourceStack source = withAllPermissions(server.createCommandSourceStack());
        var dispatcher = server.getCommands().getDispatcher();
        ParseResults<CommandSourceStack> parsed = dispatcher.parse(partialCommand, source);
        Suggestions suggestions = dispatcher.getCompletionSuggestions(parsed).join();
        *///?}

        return suggestions.getList().stream()
            .map(Suggestion::getText)
            .toList();
    }

    //? if >=26.4 {
    private static final class OperatorSuggestionContext extends ServerPlayerSuggestionContext implements PermissionContextOwner {
        private final PermissionContext permissionContext;

        private OperatorSuggestionContext(ServerPlayer player) {
            super(player);
            this.permissionContext = PermissionContext.create(player.getUUID(), PermissionContext.Type.PLAYER, PermissionLevel.OWNERS);
        }

        @Override
        public @NonNull PermissionSet permissions() {
            return PermissionSet.ALL_PERMISSIONS;
        }

        @Override
        public @NonNull PermissionContext getPermissionContext() {
            return this.permissionContext;
        }
    }
    //?}
}
