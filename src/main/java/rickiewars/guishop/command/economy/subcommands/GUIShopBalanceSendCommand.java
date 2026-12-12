package rickiewars.guishop.command.economy.subcommands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import eu.pb4.common.economy.api.EconomyAccount;
import eu.pb4.common.economy.api.EconomyCurrency;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import rickiewars.guishop.GUIShop;
import rickiewars.guishop.api.economy.impl.EconomyCompat;
import rickiewars.guishop.command.GuiShopPermission;
import rickiewars.guishop.economy.Transfer;
import rickiewars.guishop.errors.CommandErrors;

import java.math.BigInteger;

public interface GUIShopBalanceSendCommand {
    static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("send")
            .requires(GuiShopPermission.BALANCE_SEND.require())
            .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("amount", LongArgument.longArg(-1))
                    .executes(GUIShopBalanceSendCommand::run)
                ));
    }

    static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) throw CommandErrors.NEED_PLAYER.create();

        ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
        if (player == targetPlayer) throw CommandErrors.TARGET_SELF.create();

        EconomyCurrency currency = GuiShopBalanceCommands.getCurrency(context);

        BigInteger amount = BigInteger.valueOf(LongArgument.getLong(context, "amount"));
        if (amount.compareTo(BigInteger.ZERO) <= 0) throw CommandErrors.AMOUNT_MUST_BE_POSITIVE.create();

        EconomyAccount senderAccount = currency.provider().getDefaultAccount(player, currency);
        if (senderAccount == null) throw CommandErrors.ACCOUNT_NOT_FOUND.create(player.getName());

        EconomyAccount receiverAccount = currency.provider().getDefaultAccount(targetPlayer, currency);
        if (receiverAccount == null) throw CommandErrors.ACCOUNT_NOT_FOUND.create(targetPlayer.getName());

        Transfer.Result result = Transfer.send(senderAccount, receiverAccount, amount);
        if (!result.completed()) {
            throw failureFor(result, receiverAccount, currency, amount, player, targetPlayer);
        }

        context.getSource().sendSuccess(() -> Component.literal(
            "Successfully sent " + EconomyCompat.formatValue(currency, amount, false) + " to " + targetPlayer.getName().getString() + "'s account"
        ).withStyle(ChatFormatting.GREEN), false);
        return 0;
    }

    private static CommandSyntaxException failureFor(
        Transfer.Result result,
        EconomyAccount receiverAccount,
        EconomyCurrency currency,
        BigInteger amount,
        ServerPlayer sender,
        ServerPlayer receiver
    ) {
        String reason = result.failure().message().getString();
        if (result.outcome() == Transfer.Outcome.FAILED) {
            return CommandErrors.TRANSACTION_FAILED.create(reason);
        }

        // canIncreaseBalance() said this credit would work, but increaseBalance() disagreed.
        GUIShop.LOGGER.warn(
            "Economy provider '{}' accepted canIncreaseBalance() but then rejected increaseBalance() "
                + "for {} (reason: {}). This may be a bug in that provider, or a legitimate change of state "
                + "between the two calls. Please judge whether it is worth reporting to the developer of that "
                + "provider's mod. The sender is being refunded.",
            receiverAccount.provider().name().getString(),
            receiver.getName().getString(),
            reason
        );

        if (result.outcome() == Transfer.Outcome.REFUNDED) {
            return CommandErrors.TRANSACTION_FAILED.create(reason);
        }

        String formattedAmount = EconomyCompat.formatValue(currency, amount, false);
        GUIShop.LOGGER.error(
            "REFUND FAILED: {} was taken from {} but not delivered to {}, and the refund failed too "
                + "(provider: '{}', currency: '{}', refund reason: {}). "
                + "The sender's balance needs to be restored manually.",
            formattedAmount,
            sender.getName().getString(),
            receiver.getName().getString(),
            receiverAccount.provider().name().getString(),
            currency.id(),
            result.refundFailure().message().getString()
        );
        return CommandErrors.REFUND_FAILED.create(formattedAmount);
    }
}
