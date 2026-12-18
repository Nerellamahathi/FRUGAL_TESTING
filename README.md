# Frugal Testing Q1

A runnable Selenium 4/TestNG controlled marketplace that reproduces asynchronous listing transitions, a size-selector race, and corrupt cart API responses.

## Stack

- Java 25 runtime, Maven, TestNG, Selenium 4
- Chrome 159
- Node.js local marketplace
- mitmproxy 12.3.2

## Start

Terminal 1:

```powershell
cd C:\Users\mahat\Frugaltestingsection1\application
node server.js
```

Terminal 2:

```powershell
cd C:\Users\mahat\Frugaltestingsection1
$env:Q1_CORRUPT_CART='1'
& "$env:LOCALAPPDATA\Programs\Python\Python312\Scripts\mitmdump.exe" -s proxy/q1_proxy.py -s proxy/corrupt_cart_response.py --listen-port 8088
```

Terminal 3:

```powershell
cd C:\Users\mahat\Frugaltestingsection1
mvn test "-Dproxy.address=127.0.0.1:8088" "-Dcorrupt.cart=true" "-Dbrowser.headless=true"
```

Open `http://127.0.0.1:8080` directly for the demo UI.

## Evidence

- Screenshot: `evidence/screenshots/q1-race-and-cart.png`
- Execution values: `evidence/logs/q1-execution.txt`
- Test report: `target/surefire-reports/TestSuite.txt`
- Proxy scripts: `proxy/q1_proxy.py`, `proxy/corrupt_cart_response.py`
