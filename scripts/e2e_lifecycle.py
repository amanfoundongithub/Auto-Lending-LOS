#!/usr/bin/env python3
"""Run a synthetic Auto-LOS application through underwriting, funding, and servicing."""

from __future__ import annotations

import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from datetime import date
from decimal import Decimal


APP = os.getenv("AUTOLOS_APP_URL", "http://localhost:18083")
DECISION = os.getenv("AUTOLOS_DECISION_URL", "http://localhost:18084")
DOCUMENT = os.getenv("AUTOLOS_DOCUMENT_URL", "http://localhost:18087")
FUNDING = os.getenv("AUTOLOS_FUNDING_URL", "http://localhost:18088")
CUSTOMER = os.getenv("AUTOLOS_CUSTOMER_URL", "http://localhost:18132")
SERVICING = os.getenv("AUTOLOS_SERVICING_URL", "http://localhost:18199")
DEALER_ID = os.getenv("AUTOLOS_DEALER_ID", "DLR-CA-7f61d30b-8")
ROOFTOP_ID = os.getenv("AUTOLOS_ROOFTOP_ID", "RT-NSM02")
POLL_SECONDS = float(os.getenv("AUTOLOS_POLL_SECONDS", "3"))
TIMEOUT_SECONDS = int(os.getenv("AUTOLOS_TIMEOUT_SECONDS", "240"))


class ApiError(RuntimeError):
    pass


def request(method: str, url: str, body=None, headers=None):
    request_headers = dict(headers or {})
    data = None
    if body is not None:
        data = json.dumps(body).encode("utf-8")
        request_headers.setdefault("Content-Type", "application/json")
    req = urllib.request.Request(url, data=data, headers=request_headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            raw = response.read().decode("utf-8")
            result = json.loads(raw) if raw else None
            print(f"{method} {url} -> {response.status}")
            if result is not None:
                print(json.dumps(result, indent=2))
            return result
    except urllib.error.HTTPError as exc:
        raw = exc.read().decode("utf-8", errors="replace")
        raise ApiError(f"{method} {url} -> HTTP {exc.code}\n{raw}") from exc
    except urllib.error.URLError as exc:
        raise ApiError(f"{method} {url} failed: {exc.reason}") from exc


def get_application(application_id: str):
    return request("GET", f"{APP}/api/v1/applications/{application_id}")


def wait_for(application_id: str, accepted_statuses: set[str], description: str):
    deadline = time.monotonic() + TIMEOUT_SECONDS
    while time.monotonic() < deadline:
        result = get_application(application_id)
        status = result.get("status")
        print(f"Waiting for {description}; current status: {status}")
        if status in accepted_statuses:
            return result
        if status in {"DECIDED_DECLINED", "CANCELLED", "EXPIRED", "RATE_EXPIRED"}:
            raise ApiError(f"Application reached terminal status {status}; stopping lifecycle.")
        time.sleep(POLL_SECONDS)
    raise ApiError(f"Timed out waiting for {description} after {TIMEOUT_SECONDS}s")


def main():
    # Synthetic values are unique per run so customer resolution does not reuse a prior test person.
    run_id = uuid.uuid4().hex[:10]
    idempotency_key = f"curl-e2e-{run_id}"
    applicant_email = f"jordan.sample.{run_id}@example.test"
    applicant_tax_id = f"222-33-{int(run_id[:4], 16) % 10000:04d}"
    applicant_phone = f"55501{int(run_id[4:8], 16) % 10000:04d}"

    for name, base in (("application", APP), ("decision", DECISION),
                       ("document", DOCUMENT), ("funding", FUNDING),
                       ("customer", CUSTOMER), ("servicing", SERVICING)):
        request("GET", f"{base}/actuator/health")

    created = request("POST", f"{APP}/api/v1/applications", {
        "dealer": {
            "dealerId": DEALER_ID,
            "branchCode": ROOFTOP_ID,
            "channel": "WEB",
            "salesPersonId": "CURL-TEST",
        },
        "primaryApplicant": {
            "firstName": "Jordan",
            "lastName": "Sample",
            "dateOfBirth": "1992-06-20",
            "taxIdentifier": applicant_tax_id,
            "email": applicant_email,
            "mobileNumber": applicant_phone,
            "currentAddress": None,
            "employment": {
                "employmentStatus": "EMPLOYED",
                "employerName": "Example Co",
                "employerPhone": "5550102001",
                "designation": "Analyst",
                "monthsOnJob": 36,
                "statedGrossMonthlyIncome": 8000,
                "otherMonthlyIncome": 0,
            },
            "monthlyHousingExpense": 1500,
        },
        "coApplicants": [],
        "vehicle": {
            "condition": "USED",
            "vehicleIdentifier": "1HGCM82633A004352",
            "year": 2022,
            "manufacturer": "Honda",
            "model": "Accord",
            "trim": "EX",
            "odometerReading": 30000,
            "exteriorColor": "Gray",
            "msrp": 24000,
        },
        "dealStructure": [{
            "scenarioId": f"CURL-{run_id}",
            "selected": True,
            "vehicleSellingPrice": 24000,
            "cashDownPayment": 2000,
            "requestedTermMonths": 60,
            "dealerProposedApr": 8.24,
            "dealerMarkupBps": 0,
            "documentationFee": 0,
            "registrationAndTaxFee": 0,
            "tradeInDetails": None,
            "ancillaryProductRecords": [],
        }],
        "consentRecord": {
            "creditPullConsentGranted": True,
            "eSignConsentGranted": True,
            "consentTimestamp": date.today().isoformat() + "T00:00:00Z",
            "consentIpAddress": "127.0.0.1",
            "consentRecordedBy": "CURL-TEST",
        },
    }, {"Idempotency-Key": idempotency_key})

    application_id = (created or {}).get("applicationId") or (created or {}).get("id")
    if not application_id:
        raise ApiError("Create response did not include applicationId (or id).")
    print(f"Application ID: {application_id}")

    request("POST", f"{APP}/api/v1/applications/{application_id}/submit",
            headers={"Idempotency-Key": f"submit-{application_id}"})

    # Resolve asynchronous underwriting outcomes. Test runs approve manual review,
    # accept a counteroffer, and verify returned stipulations so they can continue.
    deadline = time.monotonic() + TIMEOUT_SECONDS
    while time.monotonic() < deadline:
        application = get_application(application_id)
        status = application.get("status")
        print(f"Lifecycle status: {status}")

        if status == "PENDING_MANUAL_REVIEW":
            request("POST", f"{APP}/api/v1/applications/{application_id}/workbench/decide", {
                "underwriterId": "UW-CURL",
                "underwriterRole": "SENIOR_UNDERWRITER",
                "action": "APPROVE",
                "approvedAmountOverride": None,
                "discretionaryRateDiscountBps": None,
                "overrideType": None,
                "reasonCode": "TEST",
                "justificationNotes": "Synthetic end-to-end test approval",
                "compensatingFactors": [],
                "customStipulationsToAdd": [],
                "adverseReasonsIfDeclined": [],
            })
        elif status == "DECIDED_COUNTER_OFFER":
            request("POST", f"{APP}/api/v1/applications/{application_id}/counter-offer/accept",
                    {"acceptedBy": "CURL-TEST"})
        elif status == "STIPULATIONS_PENDING":
            pending = [s for s in (application.get("stipulations") or [])
                       if s.get("status") in ("PENDING", "SUBMITTED")]
            for stipulation in pending:
                code = stipulation.get("stipulationCode")
                if not code:
                    continue
                encoded_code = urllib.parse.quote(code, safe="")
                query = urllib.parse.urlencode({
                    "underwriterId": "UW-CURL",
                    "notes": "Reviewed synthetic end-to-end test",
                })
                request("POST", f"{APP}/api/v1/applications/{application_id}/stipulations/{encoded_code}/verify?{query}")
        elif status == "CONTRACT_GENERATED":
            break
        elif status in {"DECIDED_DECLINED", "CANCELLED", "EXPIRED", "RATE_EXPIRED"}:
            raise ApiError(f"Application reached terminal status {status}; stopping lifecycle.")
        time.sleep(POLL_SECONDS)
    else:
        raise ApiError(f"Timed out waiting for contract generation after {TIMEOUT_SECONDS}s")

    request("POST", f"{APP}/api/v1/applications/{application_id}/sign", {
        "signerRole": "PRIMARY",
        "signerName": "Jordan Sample",
        "ipAddress": "127.0.0.1",
    })
    wait_for(application_id, {"CONTRACT_SIGNED"}, "contract signing")

    request("POST", f"{APP}/api/v1/applications/{application_id}/request-funding")
    funded = wait_for(application_id, {"FUNDED"}, "funding")
    loan_id = funded.get("loanId")
    if not loan_id:
        raise ApiError("Funded application response did not include loanId.")
    print(f"Loan ID: {loan_id}")

    account = request("GET", f"{SERVICING}/api/v1/servicing/loans/{loan_id}")
    payment = account.get("scheduledPayment")
    payment_date = account.get("nextDueDate") or date.today().isoformat()
    if payment is None:
        raise ApiError("Servicing account did not include scheduledPayment; refusing to guess payment amount.")
    request("POST", f"{SERVICING}/api/v1/servicing/loans/{loan_id}/payments", {
        "amount": float(Decimal(str(payment)).quantize(Decimal("0.01"))),
        "paymentDate": payment_date,
    })
    print(f"End-to-end lifecycle completed for application {application_id} / loan {loan_id}.")


if __name__ == "__main__":
    try:
        main()
    except ApiError as exc:
        print(f"E2E stopped: {exc}", file=sys.stderr)
        sys.exit(1)
