package com.autolos.contracts.enums;

/**
 * Application status for tracking the status of loan application.
 *
 * @author amanfoundongithub
 * @version 1.0.0
 *
 */
public enum ApplicationStatus {
	DRAFT, 
	SUBMITTED, 
	IN_REVIEW, 
	PENDING_MANUAL_REVIEW,
	DECIDED_APPROVED, 
	DECIDED_CONDITIONALLY_APPROVED, 
	DECIDED_COUNTER_OFFER,
    COUNTER_OFFER_ACCEPTED,
	DECIDED_DECLINED, 
	STIPULATIONS_PENDING, 
	STIPULATIONS_CLEARED, 
	RATE_EXPIRED,
	CONTRACT_GENERATED, 
	PARTIALLY_SIGNED,
	CONTRACT_SIGNED, 
	FUNDING_PENDING, 
	FUNDED, 
	CANCELLED, 
	EXPIRED
}
