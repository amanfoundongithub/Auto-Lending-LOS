package com.autolos.application.controller;

import com.autolos.application.models.ApplicationResponse;
import com.autolos.application.models.CreateApplicationRequest;
import com.autolos.application.models.SignContractRequest;
import com.autolos.application.service.LoanApplicationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
public class LoanApplicationController {

	private final LoanApplicationService service;

	public LoanApplicationController(LoanApplicationService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<ApplicationResponse> createDraft(@Valid @RequestBody CreateApplicationRequest request) {
		ApplicationResponse created = service.createDraft(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PostMapping("/{id}/submit")
	public ResponseEntity<ApplicationResponse> submit(@PathVariable String id) {
		return ResponseEntity.ok(service.submit(id));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApplicationResponse> getById(@PathVariable String id) {
		return service.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
	}

	@PostMapping("/{id}/stipulations/{stipCode}/verify")
	public ResponseEntity<ApplicationResponse> verifyStipulation(
			@PathVariable String id,
			@PathVariable String stipCode,
			@RequestParam(defaultValue = "UW-ADMIN") String underwriterId) {
		return ResponseEntity.ok(service.verifyStipulation(id, stipCode, underwriterId));
	}

	@PostMapping("/{id}/sign")
	public ResponseEntity<ApplicationResponse> signContract(
			@PathVariable String id,
			@RequestBody(required = false) SignContractRequest request,
			HttpServletRequest httpRequest) {

		String signer = (request != null && request.signerName() != null) ? request.signerName() : "Aman Raj";
		String ip = (request != null && request.ipAddress() != null) ? request.ipAddress()
				: httpRequest.getRemoteAddr();

		return ResponseEntity.ok(service.signContract(id, signer, ip));
	}

	@PostMapping("/{id}/request-funding")
	public ResponseEntity<ApplicationResponse> requestFunding(@PathVariable String id) {
		return ResponseEntity.ok(service.requestFunding(id));
	}

}
