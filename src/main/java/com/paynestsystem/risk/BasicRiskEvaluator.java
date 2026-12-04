package com.paynestsystem.risk;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.config.RoutingConfig;
import java.math.BigDecimal;

// amount sets the base risk, high bank velocity bumps it up a level

public class BasicRiskEvaluator implements RiskEvaluator {

    private final RoutingConfig config;
    private final TransactionHistory history;
    public BasicRiskEvaluator(RoutingConfig config, TransactionHistory history) {
        if (config == null || history == null) {
            throw new IllegalArgumentException("Config and History are required");
        }
        this.config = config;
        this.history = history;
    }


    @Override
    public RiskLevel evaluate(Transaction transaction) {
        RiskLevel level =  levelForAmount(transaction.getAmount());

        int recent = history.countRecent(
                transaction.getBank(), transaction.getTimestamp(), config.getVelocityWindow());
        if (recent >= config.getVelocityLimit()){
            level = stepUp(level);
        }
        return level;
    }

    private RiskLevel levelForAmount(BigDecimal amount) {
        if (amount.compareTo(config.getHighRiskAmount()) >= 0){
            return  RiskLevel.HIGH;
        }

        if (amount.compareTo(config.getMediumRiskAmount()) >= 0){
            return   RiskLevel.MEDIUM;
        }
        return  RiskLevel.LOW;
    }

    private  RiskLevel stepUp(RiskLevel level) {
        if (level == RiskLevel.LOW) {
            return RiskLevel.MEDIUM;
        }
        return  RiskLevel.HIGH;
    }
}
