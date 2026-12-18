# Test Scenarios

## Listing latency and state transition

- mitmproxy intercepts `GET /api/products`.
- The add-on randomly delays fulfillment by 3,000–6,000 ms.
- The poller uses `System.nanoTime()` and DOM observations to verify busy state, skeleton state, completion, and real cards.

## Rapid size selection

- Capture the actual skeleton-removal timestamp from `performance.now()`.
- Click the first M size selector twice with no fixed wait.
- Re-locate after stale/intercepted failures.
- Stop after five attempts or at the configured failure threshold.

## Cart corruption

- Add the first product.
- Open cart.
- mitmproxy mutates `PUT /api/cart/items/{itemId}` with `quantity: 1.5` and `price: "INVALID-PRICE"`.
- The browser validates both fields and shows an error boundary instead of accepting the payload.
