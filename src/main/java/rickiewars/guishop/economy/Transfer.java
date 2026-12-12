package rickiewars.guishop.economy;

import eu.pb4.common.economy.api.EconomyAccount;
import eu.pb4.common.economy.api.EconomyTransaction;
import rickiewars.guishop.api.economy.impl.EconomyCompat;

import java.math.BigInteger;

public interface Transfer {

    enum Outcome {
        /** The receiver was credited. */
        COMPLETED,
        /** Rejected before any money moved. */
        FAILED,
        /** The credit failed after the sender was debited, and the sender got the money back. */
        REFUNDED,
        /** The credit failed after the sender was debited, and the refund failed too. */
        REFUND_FAILED
    }

    /**
     * @param failure       the transaction that stopped the transfer, null if it completed
     * @param refundFailure the failed refund, only set for {@link Outcome#REFUND_FAILED}
     */
    record Result(Outcome outcome, EconomyTransaction failure, EconomyTransaction refundFailure) {
        public boolean completed() {
            return outcome == Outcome.COMPLETED;
        }
    }

    static Result send(EconomyAccount sender, EconomyAccount receiver, BigInteger amount) {
        EconomyTransaction canDebit = EconomyCompat.canDecreaseBalance(sender, amount);
        if (canDebit.isFailure()) return new Result(Outcome.FAILED, canDebit, null);

        EconomyTransaction canCredit = EconomyCompat.canIncreaseBalance(receiver, amount);
        if (canCredit.isFailure()) return new Result(Outcome.FAILED, canCredit, null);

        EconomyTransaction debit = EconomyCompat.decreaseBalance(sender, amount);
        if (debit.isFailure()) return new Result(Outcome.FAILED, debit, null);

        EconomyTransaction credit = EconomyCompat.increaseBalance(receiver, amount);
        if (credit.isSuccessful()) return new Result(Outcome.COMPLETED, null, null);

        EconomyTransaction refund = EconomyCompat.increaseBalance(sender, amount);
        if (refund.isSuccessful()) return new Result(Outcome.REFUNDED, credit, null);
        return new Result(Outcome.REFUND_FAILED, credit, refund);
    }
}
