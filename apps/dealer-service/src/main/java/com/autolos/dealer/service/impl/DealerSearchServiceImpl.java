package com.autolos.dealer.service.impl;

import com.autolos.dealer.domain.DealerDocument;
import com.autolos.dealer.repository.DealerRepository;
import com.autolos.dealer.service.DealerSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DealerSearchServiceImpl implements DealerSearchService {

    private final DealerRepository dealerRepository;

    @Override
    public List<DealerDocument> search(String query) {
        return dealerRepository.searchDealers(query);
    }

}
