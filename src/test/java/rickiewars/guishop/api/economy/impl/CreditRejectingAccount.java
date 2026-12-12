package rickiewars.guishop.api.economy.impl;

import eu.pb4.common.economy.api.EconomyTransaction;
import net.minecraft.network.chat.Component;
import rickiewars.guishop.api.minecraft.ResourceId;
import rickiewars.guishop.config.GuiShopConfig;

import java.math.BigInteger;
import java.util.UUID;

/// Account that refuses credits, standing in for any reason an economy provider could have to reject one.
public class CreditRejectingAccount extends GuiShopEconomyAccount {
    private int creditChecksBeforeRejecting;

    public CreditRejectingAccount(ResourceId currencyId, UUID owner) {
        this(currencyId, owner, 0);
    }

    /// Lets the first `creditChecksBeforeRejecting` credit checks pass and rejects every one after that,
    /// like a provider whose answer changes between a check and the real credit.
    public CreditRejectingAccount(ResourceId currencyId, UUID owner, int creditChecksBeforeRejecting) {
        super(
            DEFAULT_ID,
            new GuiShopConfig.AccountDefinition(currencyId.path(), "account", DEFAULT_ICON_ID),
            owner
        );
        this.creditChecksBeforeRejecting = creditChecksBeforeRejecting;
    }

    @Override
    protected EconomyTransaction guiShopCanIncreaseBalance(BigInteger value) {
        if (creditChecksBeforeRejecting > 0) {
            creditChecksBeforeRejecting--;
            return super.guiShopCanIncreaseBalance(value);
        }
        BigInteger balance = guiShopBalance();
        return newTransaction(false, Component.literal("Credit rejected"), balance, balance, BigInteger.ZERO);
    }
}
