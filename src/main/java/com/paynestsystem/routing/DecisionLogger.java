package com.paynestsystem.routing;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.risk.RiskLevel;


// one readable line per routing decision, for audit review

public class DecisionLogger {

    public String format(Transaction transaction, RouteDecision decision, RiskLevel risk) {
        String provider = decision.getSelectedProvider() == null
                ? "none"
                : decision.getSelectedProvider().getName();
        return "[RouteDecision] time=" + transaction.getTimestamp()
                + " bank=" + transaction.getBank()
                + " amount=" + transaction.getAmount()
                + " risk=" + risk
                + " provider=" + provider
                + " fallback=" + decision.isFallbackUsed()
                + " rules=" + decision.getAppliedRules()
                + " reason=" + decision.getReason();
    }

    public void log(Transaction transaction, RouteDecision decision, RiskLevel risk) {
        System.out.println(format(transaction, decision, risk));
    }
}
