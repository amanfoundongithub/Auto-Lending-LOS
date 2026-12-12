package com.autolos.document.service;

import com.autolos.contracts.events.ApplicationReadyForContractPayload;

public interface TILADisclosureService {
    void generateTILADisclosure(ApplicationReadyForContractPayload payload);
}
