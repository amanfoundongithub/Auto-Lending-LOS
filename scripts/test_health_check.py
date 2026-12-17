from concurrent.futures import ThreadPoolExecutor, as_completed
import sys
import time
import requests

# Define list of services along with their ports
SERVICES = [
  ("api-gateway", 18053),
  ("iam-service", 8090),
  ("dealer-service", 18073),
  ("application-service", 18083),
  ("decision-service", 18084),
  ("collateral-service", 18085),
  ("credit-service", 18086),
  ("document-service", 18087),
  ("funding-service", 18088),
  ("fraud-detection-service", 9963),
  ("customer-service", 18132),
  ("servicing-service", 18199),
  ("income-service", 18355),
]

# Define port of the services
HOST = "http://localhost"

# Define timeout (in seconds)
TIMEOUT_SECONDS = 3.0

def check_service(name: str, port: int) -> tuple[str, int, str, float, str]:
  url = f"{HOST}:{port}/actuator/health"
  start = time.perf_counter()
  try:
    resp = requests.get(url, timeout=TIMEOUT_SECONDS)
    latency_ms = (time.perf_counter() - start) * 1000
    if resp.status_code == 200:
      status = resp.json().get("status", "UP")
      return name, port, status, latency_ms, ""
    return name, port, f"HTTP_{resp.status_code}", latency_ms, ""
  except requests.RequestException as exc:
    latency_ms = (time.perf_counter() - start) * 1000
    return name, port, "DOWN", latency_ms, str(exc.__class__.__name__)

def main() -> int:
  print(f"{'SERVICE':<26} {'PORT':<7} {'STATUS':<10} {'LATENCY':<10} DETAIL")
  print("-" * 72)

  results = []
  with ThreadPoolExecutor(max_workers=len(SERVICES)) as pool:
    futures = [pool.submit(check_service, name, port) for name, port in SERVICES]
    for fut in as_completed(futures):
      results.append(fut.result())

  # Sort consistently by service list order
  order = {name: i for i, (name, _) in enumerate(SERVICES)}
  results.sort(key=lambda r: order[r[0]])

  down_count = 0
  for name, port, status, latency_ms, detail in results:
    if status != "UP":
      down_count += 1
    print(f"{name:<26} {port:<7} {status:<10} {latency_ms:6.1f} ms  {detail}")

  print("-" * 72)
  print(f"UP: {len(SERVICES) - down_count}/{len(SERVICES)}")
  return 0 if down_count == 0 else 1


if __name__ == "__main__":
  sys.exit(main())
