# Architecture

## Sandbox boundary

This is a controlled local marketplace, not a production micro-frontend. It emulates MFE complexity through independently rendered modules and observable shared state:

- Product Listing Module: fetches `/api/products`, owns `aria-busy`, and renders/removes skeleton cards.
- Product Card Module: renders card image, price, size controls, and add-to-cart action.
- Size Selector Module: owns selected size within the first card.
- Shared Cart State: receives cart items from the add endpoint and supplies the cart module.
- Cart Module: reads cart state and sends quantity updates.

## API boundaries

- `GET /api/products`
- `POST /api/cart/items`
- `GET /api/cart`
- `PUT /api/cart/items/{itemId}`

## Loading sequence

1. INITIAL
2. PRODUCT REQUEST STARTED
3. `aria-busy="true"`
4. skeleton elements visible
5. product response received
6. `aria-busy="false"`
7. skeleton nodes removed
8. real product cards visible

`MutationObserver` records skeleton removal; Selenium polls monotonic DOM state rather than container visibility alone.

## MFE justification

The sandbox reproduces independent module mount/unmount, asynchronous API completion, structural DOM replacement, shared cart synchronization, and observable error handling. It is honest emulation rather than a claim of deployed MFE infrastructure.
