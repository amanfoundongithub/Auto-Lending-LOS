package com.autolos.application.calculator;

import com.autolos.application.domain.ApplicationDocument;
import com.autolos.application.domain.DealerOptionDetails;

public interface DeskingCalculator {
    DealerOptionDetails calculate(DealerOptionDetails deal, ApplicationDocument application);
}
