from mitmproxy import http
import random
import time
import uuid
import os

"""
Adds a random 3-6 second delay to product-list responses.
Run: mitmdump -s proxy/q1_proxy.py --listen-port 8088
"""


def response(flow: http.HTTPFlow) -> None:
    if flow.request.method == 'GET' and '/api/products' in flow.request.pretty_url:
        correlation_id = str(uuid.uuid4())
        started_ns = time.time_ns()
        delay_ms = random.randint(3000, 6000)
        time.sleep(delay_ms / 1000.0)
        finished_ns = time.time_ns()
        flow.response.headers['X-Q1-Correlation-ID'] = correlation_id
        flow.response.headers['X-Q1-Delay-Ms'] = str(delay_ms)
        line = (
            f"Q1_PROXY request_url={flow.request.pretty_url} correlation_id={correlation_id} "
            f"request_time_ns={started_ns} response_time_ns={finished_ns} "
            f"delay_ms={delay_ms} status={flow.response.status_code}"
        )
        print(line, flush=True)
        evidence_dir = os.path.join(os.getcwd(), 'evidence', 'logs')
        os.makedirs(evidence_dir, exist_ok=True)
        with open(os.path.join(evidence_dir, 'q1-proxy.txt'), 'a', encoding='utf-8') as log:
            log.write(line + '\n')
