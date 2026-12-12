package rickiewars.guishop.economy;

import eu.pb4.common.economy.api.EconomyAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rickiewars.guishop.EconomyTest;
import rickiewars.guishop.api.economy.impl.CreditRejectingAccount;
import rickiewars.guishop.api.economy.impl.EconomyCompat;
import rickiewars.guishop.api.minecraft.impl.TestPlayer;

import java.math.BigInteger;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static rickiewars.guishop.economy.Transfer.Outcome.*;

public class TransferTest extends EconomyTest {

    private static final BigInteger AMOUNT = BigInteger.valueOf(30);

    private final UUID senderId = UUID.randomUUID();
    private final UUID receiverId = UUID.randomUUID();

    EconomyAccount sender;
    EconomyAccount receiver;

    @BeforeEach
    void setup() {
        sender = new TestPlayer(senderId).addDefaultAccount(economy.currencyCreditsId);
        receiver = new TestPlayer(receiverId).addDefaultAccount(economy.currencyCreditsId);

        EconomyCompat.setBalance(sender, BigInteger.valueOf(100));
        EconomyCompat.setBalance(receiver, BigInteger.valueOf(5));
    }

    @Test
    void sendMovesMoneyFromSenderToReceiver() {
        Transfer.Result result = Transfer.send(sender, receiver, AMOUNT);

        assertEquals(COMPLETED, result.outcome());
        assertEquals(70, EconomyCompat.balance(sender).longValueExact());
        assertEquals(35, EconomyCompat.balance(receiver).longValueExact());
    }

    @Test
    void sendFailsWithoutMovingMoneyIfSenderCannotAfford() {
        Transfer.Result result = Transfer.send(sender, receiver, BigInteger.valueOf(101));

        assertEquals(FAILED, result.outcome());
        assertNotNull(result.failure());
        assertEquals(100, EconomyCompat.balance(sender).longValueExact());
        assertEquals(5, EconomyCompat.balance(receiver).longValueExact());
    }

    @Test
    void sendFailsWithoutMovingMoneyIfReceiverRejectsTheCreditCheck() {
        receiver = new CreditRejectingAccount(economy.currencyCreditsId, receiverId);

        Transfer.Result result = Transfer.send(sender, receiver, AMOUNT);

        assertEquals(FAILED, result.outcome());
        assertEquals(100, EconomyCompat.balance(sender).longValueExact());
    }

    @Test
    void sendRefundsSenderIfCreditFailsAfterTheCheckPassed() {
        // Accepts the credit check, then rejects the real credit.
        receiver = new CreditRejectingAccount(economy.currencyCreditsId, receiverId, 1);

        Transfer.Result result = Transfer.send(sender, receiver, AMOUNT);

        assertEquals(REFUNDED, result.outcome());
        assertNotNull(result.failure(), "the failed credit should be reported");
        assertNull(result.refundFailure());
        assertEquals(100, EconomyCompat.balance(sender).longValueExact(), "sender should have the money back");
        assertEquals(5, EconomyCompat.balance(receiver).longValueExact());
    }

    @Test
    void sendReportsRefundFailureIfTheRefundIsRejectedToo() {
        receiver = new CreditRejectingAccount(economy.currencyCreditsId, receiverId, 1);
        sender = new CreditRejectingAccount(economy.currencyCreditsId, senderId);

        Transfer.Result result = Transfer.send(sender, receiver, AMOUNT);

        assertEquals(REFUND_FAILED, result.outcome());
        assertNotNull(result.failure(), "the failed credit should be reported");
        assertNotNull(result.refundFailure(), "the failed refund should be reported");
        assertEquals(70, EconomyCompat.balance(sender).longValueExact(), "sender should stay 30 short, was the failing refund simulated properly?");
        assertEquals(5, EconomyCompat.balance(receiver).longValueExact());
    }
}
