package com.autolos.dealer.service.impl;

import com.autolos.contracts.dto.DealerReserveCalculationRequest;
import com.autolos.contracts.dto.DealerReserveDetails;
import com.autolos.contracts.enums.DealerTier;
import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.domain.DealerProgramTerms;
import com.autolos.contracts.enums.DealerStatus;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerReserveService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DealerReserveServiceImpl implements DealerReserveService {

    private static final BigDecimal APR_FLOOR = new BigDecimal("2.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE_HUNDRED = new BigDecimal("1200");
    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;

    private final DealerRepository dealerRepository;

    @Override
    public DealerReserveDetails calculateReserve(String dealerId, DealerReserveCalculationRequest request) {
        DealerDocument dealer = dealerRepository.findById(dealerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dealer not found"));

        if (dealer.getStatus() != DealerStatus.ACTIVE && dealer.getStatus() != DealerStatus.PROBATION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Dealer status is not eligible for pricing: " + dealer.getStatus());
        }

        DealerTier tier = dealer.getDealerTier() == null ? DealerTier.STANDARD : dealer.getDealerTier();
        DealerProgramTerms configuredTerms = dealer.getProgramTerms();
        if (configuredTerms == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Dealer program terms are not configured");
        }
        DealerProgramTerms terms = configuredTerms.withDefaultsFrom(tier);

        int maxMarkupBps = request.termMonths() > 72
            ? terms.getMaxMarkupBpsExtendedTerm()
            : terms.getMaxMarkupBpsStandard();
        int appliedMarkupBps = Math.min(request.requestedMarkupBps(), maxMarkupBps);

        BigDecimal baseBuyRate = request.baseTierBuyRate()
            .add(tier.getBuyRateAdjustment())
            .subtract(BigDecimal.valueOf(request.discretionaryRateDiscountBps()).movePointLeft(2))
            .max(APR_FLOOR);
        BigDecimal markupRate = BigDecimal.valueOf(appliedMarkupBps).movePointLeft(2);
        BigDecimal contractApr = baseBuyRate.add(markupRate);

        BigDecimal buyPayment = monthlyPayment(request.amountFinanced(), baseBuyRate, request.termMonths());
        BigDecimal contractPayment = monthlyPayment(request.amountFinanced(), contractApr, request.termMonths());
        BigDecimal totalInterestSpread = contractPayment.subtract(buyPayment)
            .max(BigDecimal.ZERO)
            .multiply(BigDecimal.valueOf(request.termMonths()))
            .setScale(2, RoundingMode.HALF_UP);

        BigDecimal dealerSplitRatio = terms.getReserveSplitPercent().movePointLeft(2);
        BigDecimal dealerReserveShare = totalInterestSpread.multiply(dealerSplitRatio)
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal lenderRetainedReserve = totalInterestSpread.subtract(dealerReserveShare)
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal flatOriginationFee = terms.getFlatOriginationFee() == null
            ? BigDecimal.ZERO : terms.getFlatOriginationFee();
        BigDecimal upfrontReserve = dealerReserveShare.add(flatOriginationFee).setScale(2, RoundingMode.HALF_UP);

        return new DealerReserveDetails(
            dealerId,
            tier,
            request.baseTierBuyRate(),
            baseBuyRate,
            markupRate,
            contractApr,
            request.amountFinanced(),
            request.termMonths(),
            buyPayment,
            contractPayment,
            totalInterestSpread,
            dealerSplitRatio,
            upfrontReserve,
            lenderRetainedReserve,
            upfrontReserve.compareTo(BigDecimal.ZERO) > 0
        );
    }

    private BigDecimal monthlyPayment(BigDecimal principal, BigDecimal annualApr, int months) {
        BigDecimal monthlyRate = annualApr.divide(TWELVE_HUNDRED, MATH_CONTEXT);
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }

        BigDecimal growth = BigDecimal.ONE.add(monthlyRate, MATH_CONTEXT).pow(months, MATH_CONTEXT);
        BigDecimal payment = principal.multiply(monthlyRate, MATH_CONTEXT).multiply(growth, MATH_CONTEXT)
            .divide(growth.subtract(BigDecimal.ONE, MATH_CONTEXT), MATH_CONTEXT);
        return payment.setScale(2, RoundingMode.HALF_UP);
    }
}
