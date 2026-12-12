package com.autolos.application.service.impl;

import com.autolos.application.domain.LoanApplicationDocument;
import com.autolos.application.mapper.ApplicationMapper;
import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.repository.LoanApplicationRepository;
import com.autolos.application.service.ApplicationLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ApplicationLifecycleServiceImpl implements ApplicationLifecycleService {

    private final LoanApplicationRepository repository;
    private final ApplicationMapper         mapper;

    @Override
    public Optional<ApplicationResponse> getById(String applicationId) {
        return repository.findById(applicationId).map(this::toRes);
    }

    private ApplicationResponse toRes(LoanApplicationDocument doc) {
        return mapper.toResponse(doc);
    }

}
