from mitmproxy import http

"""
mitmproxy add-on for Frugal Q1.
Run: mitmdump -s proxy/corrupt_cart_response.py --listen-port 8088

Corruption is deliberately applied only to PUT /api/cart/items/* responses.
Set Q1_CORRUPT_CART=1 to enable it. Product-list delays are handled by q1_proxy.py.
"""
import os
import json


def response(flow: http.HTTPFlow) -> None:
    if os.getenv('Q1_CORRUPT_CART') != '1':
        return
    url = flow.request.pretty_url
    if flow.request.method == 'PUT' and '/api/cart/items/' in url:
        try:
            original = json.loads(flow.response.get_content())
        except Exception:
            return
        if 'item' in original:
            original['item']['quantity'] = 1.5
            original['item']['price'] = 'INVALID-PRICE'
            original['injectedBy'] = 'mitmproxy:corrupt_cart_response.py'
            flow.response.set_content(json.dumps(original).encode('utf-8'))
            flow.response.headers['Content-Type'] = 'application/json'
            flow.response.headers['X-Q1-Corruption'] = 'cart-quantity-price'
            os.makedirs(os.path.join(os.getcwd(), 'evidence', 'logs'), exist_ok=True)
            with open(os.path.join(os.getcwd(), 'evidence', 'logs', 'q1-cart-corruption.txt'), 'a', encoding='utf-8') as log:
                log.write("corruption=cart-quantity-price url=" + url
                          + " quantity=1.5 price=INVALID-PRICE source=mitmproxy/corrupt_cart_response.py\n")
