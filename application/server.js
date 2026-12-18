const http = require('http');
const fs = require('fs');
const path = require('path');

const port = Number(process.env.PORT || 8080);
const publicDir = __dirname;
const products = [
  {id: 'p1', name: 'Tempo Runner', price: 1299, image: 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600&auto=format&fit=crop'},
  {id: 'p2', name: 'City Flex', price: 1799, image: 'https://images.unsplash.com/photo-1549298916-b41d501d3772?w=600&auto=format&fit=crop'},
  {id: 'p3', name: 'Court Classic', price: 1499, image: 'https://images.unsplash.com/photo-1460353581641-37baddab0fa2?w=600&auto=format&fit=crop'},
  {id: 'p4', name: 'Trail Shift', price: 2199, image: 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?w=600&auto=format&fit=crop'}
];
let cart = [];
let nextOrderNumber = 1001;

function json(res, status, body) {
  res.writeHead(status, {'Content-Type': 'application/json', 'Cache-Control': 'no-store'});
  res.end(JSON.stringify(body));
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', chunk => data += chunk);
    req.on('end', () => { try { resolve(data ? JSON.parse(data) : {}); } catch (error) { reject(error); } });
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host}`);

  if (req.method === 'GET' && url.pathname === '/api/products') {
    return json(res, 200, {products, requestId: `demo-${Date.now()}`});
  }
  if (req.method === 'POST' && url.pathname === '/api/cart/items') {
    try {
      const body = await readJson(req);
      const product = products.find(item => item.id === body.productId);
      if (!product) return json(res, 404, {error: 'Product not found'});
      const existing = cart.find(item => item.productId === product.id);
      if (existing) existing.quantity += 1;
      else cart.push({itemId: `cart-${cart.length + 1}`, productId: product.id, name: product.name, price: product.price, quantity: 1, size: body.size || 'M'});
      return json(res, 201, {cart});
    } catch (error) { return json(res, 400, {error: 'Invalid JSON'}); }
  }
  if (req.method === 'POST' && url.pathname === '/api/orders') {
    try {
      const body = await readJson(req);
      if (!body.name || !body.email || !body.address || !cart.length) {
        return json(res, 400, {error: 'Complete customer details and a non-empty cart are required'});
      }
      const order = {
        orderNumber: `FS-${nextOrderNumber++}`,
        name: body.name,
        email: body.email,
        address: body.address,
        city: body.city,
        postal: body.postal,
        items: cart.map(item => ({...item})),
        total: cart.reduce((sum, item) => sum + item.price * item.quantity, 0),
        placedAt: new Date().toISOString()
      };
      cart = [];
      return json(res, 201, {order});
    } catch (error) { return json(res, 400, {error: 'Invalid JSON'}); }
  }
  if (req.method === 'GET' && url.pathname === '/api/cart') {
    return json(res, 200, {items: cart, total: cart.reduce((sum, item) => sum + item.price * item.quantity, 0)});
  }
  if (req.method === 'PUT' && url.pathname.startsWith('/api/cart/items/')) {
    try {
      const body = await readJson(req);
      const itemId = url.pathname.split('/').pop();
      const item = cart.find(entry => entry.itemId === itemId);
      if (!item) return json(res, 404, {error: 'Cart item not found'});
      if (!Number.isInteger(body.quantity) || body.quantity < 1) {
        return json(res, 422, {error: 'Invalid quantity', quantity: body.quantity});
      }
      item.quantity = body.quantity;
      return json(res, 200, {item, total: cart.reduce((sum, entry) => sum + entry.price * entry.quantity, 0)});
    } catch (error) { return json(res, 400, {error: 'Invalid JSON'}); }
  }

  const fileName = url.pathname === '/' ? 'index.html' : url.pathname.slice(1);
  const filePath = path.join(publicDir, fileName);
  if (!filePath.startsWith(publicDir) || !fs.existsSync(filePath)) return json(res, 404, {error: 'Not found'});
  const ext = path.extname(filePath);
  const contentType = ext === '.html' ? 'text/html' : ext === '.js' ? 'application/javascript' : ext === '.css' ? 'text/css' : 'application/octet-stream';
  res.writeHead(200, {'Content-Type': contentType});
  fs.createReadStream(filePath).pipe(res);
});

server.listen(port, '127.0.0.1', () => console.log(`Frugal Q1 sandbox listening at http://127.0.0.1:${port}`));
