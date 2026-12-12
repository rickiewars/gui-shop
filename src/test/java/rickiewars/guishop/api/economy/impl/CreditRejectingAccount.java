package rickiewars.guishop.api.economy.impl;

import eu.pb4.common.economy.api.EconomyTransaction;
import net.minecraft.network.chat.Component;
import rickiewars.guishop.api.minecraft.ResourceId;
import rickiewars.guishop.config.GuiShopConfig;

import java.math.BigInteger;
import java.util.UUID;

/// Account that refuses every credit, standing in for any reason an economy provider could have to reject one.
public class CreditRejectingAccount extends GuiShopEconomyAccount {

    public CreditRejectingAccount(ResourceId currencyId, UUID owner) {
        super(
            DEFAULT_ID,
            new GuiShopConfig.AccountDefinition(currencyId.path(), "account", DEFAULT_ICON_ID),
            owner
        );
    }

    @Override
    protected EconomyTransaction guiShopCanIncreaseBalance(BigInteger value) {
        BigInteger balance = guiShopBalance();
        return newTransaction(false, Component.literal("Credit rejected"), balance, balance, BigInteger.ZERO);
    }
}
