package com.autolos.dealer.service;

import com.autolos.dealer.domain.DealerDocument;

import java.util.List;

public interface DealerSearchService {
    List<DealerDocument> search(String query);
}
